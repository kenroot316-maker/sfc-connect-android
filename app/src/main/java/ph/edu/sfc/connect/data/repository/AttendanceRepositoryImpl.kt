package ph.edu.sfc.connect.data.repository

import java.io.IOException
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
        if (!RoleAccessPolicy.canMarkClassAttendance(role)) return Result.failure(AttendanceFailure.Forbidden)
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

    private suspend fun <T> request(block: suspend (String, String) -> Result<T>): Result<T> {
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(AttendanceFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(AttendanceFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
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
    data object TooManyRequests : AttendanceFailure("Please wait before trying again.")
    data object ServiceUnavailable : AttendanceFailure("The attendance service is temporarily unavailable.")
    data object NetworkUnavailable : AttendanceFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : AttendanceFailure("The school service returned an invalid attendance response.")
    data object RequestRejected : AttendanceFailure("The attendance request was rejected.")
    data object Unexpected : AttendanceFailure("Something went wrong while loading attendance.")
}
