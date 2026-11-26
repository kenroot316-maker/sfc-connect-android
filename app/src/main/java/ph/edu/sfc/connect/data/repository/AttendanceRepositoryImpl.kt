package ph.edu.sfc.connect.data.repository

import java.io.IOException
import kotlinx.coroutines.CancellationException
import ph.edu.sfc.connect.data.remote.attendance.*
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.repository.AttendanceRepository
import retrofit2.Response

/** Faculty roll-call adapter. Write requests are made only from an explicit save action. */
class AttendanceRepositoryImpl(
    private val api: AttendanceApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : AttendanceRepository {
    override suspend fun roster(loadId: String, date: String): Result<AttendanceRosterDto> {
        if (role != "FACULTY") return Result.failure(AttendanceFailure.Forbidden)
        return request { token, campus -> api.roster(token, campus, loadId, date).checked() }
    }

    override suspend fun mark(
        loadId: String,
        date: String,
        records: List<Pair<String, String>>
    ): Result<AttendanceSaveResultDto> {
        if (role != "FACULTY") return Result.failure(AttendanceFailure.Forbidden)
        if (records.isEmpty()) return Result.failure(AttendanceFailure.EmptyMarking)
        val payload = MarkAttendanceRequestDto(
            loadId = loadId,
            date = date,
            records = records.map { AttendanceMarkRowDto(it.first, it.second) }
        )
        return request { token, campus -> api.mark(token, campus, payload).checked() }
    }

    override suspend fun listSessions(
        date: String,
        sectionId: String?,
        loadId: String?
    ): Result<AttendanceSessionListDto> {
        if (!canReadAttendanceSessionRole(role)) return Result.failure(AttendanceFailure.Forbidden)
        if (!date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) return Result.failure(AttendanceFailure.InvalidRequest)
        return request { token, campus ->
            api.listSessions(token, campus, date, sectionId?.trim()?.takeIf(String::isNotBlank), loadId?.trim()?.takeIf(String::isNotBlank)).checked()
        }
    }

    override suspend fun openSession(request: AttendanceOpenSessionRequestDto): Result<AttendanceSessionBoardDto> {
        if (!canWriteAttendanceSessionRole(role)) return Result.failure(AttendanceFailure.Forbidden)
        val hasLoad = !request.loadId.isNullOrBlank()
        val hasSection = !request.sectionId.isNullOrBlank()
        if (hasLoad == hasSection) return Result.failure(AttendanceFailure.InvalidRequest)
        if (request.date != null && !request.date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) return Result.failure(AttendanceFailure.InvalidRequest)
        if (request.graceMinutes !in 0..240) return Result.failure(AttendanceFailure.InvalidRequest)
        if ((request.startsAt != null && !request.startsAt.matches(Regex("\\d{1,2}:\\d{2}"))) ||
            (request.endsAt != null && !request.endsAt.matches(Regex("\\d{1,2}:\\d{2}")))
        ) return Result.failure(AttendanceFailure.InvalidRequest)
        if ((request.startsAt == null) != (request.endsAt == null)) return Result.failure(AttendanceFailure.InvalidRequest)
        return request { token, campus ->
            api.openSession(token, campus, request.copy(
                loadId = request.loadId?.trim()?.takeIf(String::isNotBlank),
                sectionId = request.sectionId?.trim()?.takeIf(String::isNotBlank)
            )).checked()
        }
    }

    override suspend fun sessionBoard(sessionId: String): Result<AttendanceSessionBoardDto> {
        if (!canReadAttendanceSessionRole(role)) return Result.failure(AttendanceFailure.Forbidden)
        if (sessionId.isBlank()) return Result.failure(AttendanceFailure.InvalidRequest)
        return request { token, campus -> api.sessionBoard(token, campus, sessionId).checked() }
    }

    override suspend fun closeSession(sessionId: String): Result<AttendanceSessionBoardDto> {
        if (!canWriteAttendanceSessionRole(role)) return Result.failure(AttendanceFailure.Forbidden)
        if (sessionId.isBlank()) return Result.failure(AttendanceFailure.InvalidRequest)
        return request { token, campus -> api.closeSession(token, campus, sessionId).checked() }
    }

    override suspend fun scanSession(
        sessionId: String,
        idValue: String,
        kind: String,
        deviceLabel: String
    ): Result<AttendanceSessionScanResponseDto> {
        if (!canWriteAttendanceSessionRole(role)) return Result.failure(AttendanceFailure.Forbidden)
        if (sessionId.isBlank() || idValue.isBlank() || idValue.length > 80 || kind !in setOf("IN", "OUT") || deviceLabel.length > 60) {
            return Result.failure(AttendanceFailure.InvalidRequest)
        }
        return request { token, campus ->
            api.scanSession(token, campus, AttendanceSessionScanRequestDto(sessionId, idValue.trim(), kind, deviceLabel.take(60))).checked()
        }
    }

    override suspend fun scanLog(
        from: String?,
        to: String?,
        sessionId: String?,
        limit: Int
    ): Result<AttendanceScanLogDto> {
        if (!canReadAttendanceSessionRole(role)) return Result.failure(AttendanceFailure.Forbidden)
        if (limit !in 1..200 ||
            (from != null && !from.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) ||
            (to != null && !to.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
        ) return Result.failure(AttendanceFailure.InvalidRequest)
        return request { token, campus ->
            api.scanLog(token, campus, from, to, sessionId?.takeIf(String::isNotBlank), limit).checked()
        }
    }

    private suspend fun <T> request(block: suspend (String, String) -> Result<T>): Result<T> {
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(AttendanceFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(AttendanceFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: IOException) { Result.failure(AttendanceFailure.NetworkUnavailable) }
        catch (_: Exception) { Result.failure(AttendanceFailure.Unexpected) }
    }

    private fun <T> Response<T>.checked(): Result<T> {
        if (!isSuccessful) return Result.failure(when (code()) {
            401 -> AttendanceFailure.SessionExpired
            403 -> AttendanceFailure.Forbidden
            404 -> AttendanceFailure.NoClassFound
            409 -> AttendanceFailure.Conflict
            429 -> AttendanceFailure.TooManyRequests
            in 500..599 -> AttendanceFailure.ServiceUnavailable
            else -> AttendanceFailure.RequestRejected
        })
        return body()?.let { Result.success(it) } ?: Result.failure(AttendanceFailure.InvalidResponse)
    }
}

sealed class AttendanceFailure(message: String) : Exception(message) {
    data object CampusContextRequired : AttendanceFailure("Your account does not have a campus context.")
    data object SessionUnavailable : AttendanceFailure("Your sign-in session is unavailable.")
    data object SessionExpired : AttendanceFailure("Your session has expired. Sign in again.")
    data object Forbidden : AttendanceFailure("You are not permitted to manage attendance for this class.")
    data object NoClassFound : AttendanceFailure("This class or attendance roster could not be found.")
    data object Conflict : AttendanceFailure("Attendance could not be saved because the class or date changed. Refresh and try again.")
    data object EmptyMarking : AttendanceFailure("Mark at least one learner before saving attendance.")
    data object InvalidRequest : AttendanceFailure("Check the class, date, scan ID and time window, then try again.")
    data object TooManyRequests : AttendanceFailure("Please wait before trying again.")
    data object ServiceUnavailable : AttendanceFailure("The attendance service is temporarily unavailable.")
    data object NetworkUnavailable : AttendanceFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : AttendanceFailure("The school service returned an invalid attendance response.")
    data object RequestRejected : AttendanceFailure("The attendance request was rejected.")
    data object Unexpected : AttendanceFailure("Something went wrong while loading attendance.")
}
