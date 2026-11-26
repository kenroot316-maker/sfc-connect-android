package ph.edu.sfc.connect.data.repository

import java.io.IOException
import kotlinx.coroutines.CancellationException
import ph.edu.sfc.connect.data.remote.attendance.AttendanceApi
import ph.edu.sfc.connect.data.remote.attendance.StaffAttendanceScanRequestDto
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.repository.StaffAttendanceRepository
import retrofit2.Response

class StaffAttendanceRepositoryImpl(
    private val api: AttendanceApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : StaffAttendanceRepository {
    override suspend fun myMonth(month: String) = request { bearer, campus ->
        if (!month.matches(Regex("\\d{4}-\\d{2}"))) {
            return@request Result.failure(StaffAttendanceFailure.InvalidRequest)
        }
        api.staffMonth(bearer, campus, month).checked()
    }

    override suspend fun staffDay(date: String) = request { bearer, campus ->
        if (!canReadStaffAttendanceDayRole(role)) return@request Result.failure(StaffAttendanceFailure.Forbidden)
        if (!date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
            return@request Result.failure(StaffAttendanceFailure.InvalidRequest)
        }
        api.staffDay(bearer, campus, date).checked()
    }

    override suspend fun scan(kind: String) = request { bearer, campus ->
        if (!canScanStaffAttendanceRole(role)) return@request Result.failure(StaffAttendanceFailure.Forbidden)
        if (kind !in setOf("IN", "OUT")) return@request Result.failure(StaffAttendanceFailure.InvalidRequest)
        api.staffScan(bearer, campus, StaffAttendanceScanRequestDto(kind)).checked()
    }

    private suspend fun <T> request(block: suspend (String, String) -> Result<T>): Result<T> {
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(StaffAttendanceFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(StaffAttendanceFailure.SessionUnavailable)
        return try {
            block("Bearer $token", campus)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            Result.failure(StaffAttendanceFailure.NetworkUnavailable)
        } catch (_: Exception) {
            Result.failure(StaffAttendanceFailure.Unexpected)
        }
    }

    private fun <T> Response<T>.checked(): Result<T> {
        if (!isSuccessful) {
            return Result.failure(when (code()) {
                401 -> StaffAttendanceFailure.SessionExpired
                403 -> StaffAttendanceFailure.Forbidden
                404 -> StaffAttendanceFailure.NotFound
                409 -> StaffAttendanceFailure.Conflict
                429 -> StaffAttendanceFailure.TooManyRequests
                in 500..599 -> StaffAttendanceFailure.ServiceUnavailable
                else -> StaffAttendanceFailure.RequestRejected
            })
        }
        return body()?.let { Result.success(it) }
            ?: Result.failure(StaffAttendanceFailure.InvalidResponse)
    }
}

internal fun canReadStaffAttendanceWorkspaceRole(role: String): Boolean =
    role in setOf(
        "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN",
        "FACULTY", "ACCOUNTING", "FFC", "HR_OFFICER"
    )

internal fun canReadStaffAttendanceDayRole(role: String): Boolean =
    role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")

internal fun canScanStaffAttendanceRole(role: String): Boolean =
    role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY")

sealed class StaffAttendanceFailure(message: String) : Exception(message) {
    data object CampusContextRequired : StaffAttendanceFailure("A campus context is required for staff attendance.")
    data object SessionUnavailable : StaffAttendanceFailure("Your sign-in session is unavailable.")
    data object SessionExpired : StaffAttendanceFailure("Your session has expired. Sign in again.")
    data object Forbidden : StaffAttendanceFailure("Your role is not permitted to perform this staff attendance action.")
    data object NotFound : StaffAttendanceFailure("The staff attendance record was not found.")
    data object Conflict : StaffAttendanceFailure("This scan conflicts with an attendance event already recorded today.")
    data object TooManyRequests : StaffAttendanceFailure("Please wait before trying again.")
    data object ServiceUnavailable : StaffAttendanceFailure("The staff attendance service is temporarily unavailable.")
    data object NetworkUnavailable : StaffAttendanceFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : StaffAttendanceFailure("The school service returned an invalid staff attendance response.")
    data object InvalidRequest : StaffAttendanceFailure("Choose a valid attendance month, date or scan action.")
    data object RequestRejected : StaffAttendanceFailure("The staff attendance request was rejected.")
    data object Unexpected : StaffAttendanceFailure("Unable to load staff attendance right now.")
}
