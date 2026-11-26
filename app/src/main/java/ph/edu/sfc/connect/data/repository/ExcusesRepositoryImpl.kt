package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.excuses.*
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.repository.ExcusesRepository
import retrofit2.Response

class ExcusesRepositoryImpl(
    private val api: ExcusesApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : ExcusesRepository {
    private val reviewerRoles = setOf("FACULTY", "REGISTRAR", "PRINCIPAL", "DEAN", "CAMPUS_ADMIN", "SUPER_ADMIN")

    override suspend fun loadMyLetters(): Result<ExcuseListDto> {
        if (role != "PARENT") return Result.failure(ExcusesFailure.Forbidden)
        return request { token, campus -> api.mine(token, campus).checked() }
    }

    override suspend fun loadReviewQueue(): Result<ExcuseListDto> {
        if (role !in reviewerRoles) return Result.failure(ExcusesFailure.Forbidden)
        return request { token, campus -> api.list(token, campus, status = "PENDING").checked() }
    }

    override suspend fun loadSummary(): Result<ExcuseSummaryDto> {
        if (role != "PARENT" && role !in reviewerRoles) return Result.failure(ExcusesFailure.Forbidden)
        return request { token, campus -> api.summary(token, campus).checked() }
    }

    override suspend fun submit(studentId: String, date: String, reason: String): Result<ExcuseLetterDto> {
        if (role != "PARENT" && role != "SUPER_ADMIN") return Result.failure(ExcusesFailure.Forbidden)
        if (studentId.isBlank() || !date.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) || reason.isBlank()) {
            return Result.failure(ExcusesFailure.InvalidInput)
        }
        val body = CreateExcuseRequestDto(studentId, date, reason.trim())
        return request { token, campus -> api.submit(token, campus, body).checked() }
    }

    override suspend fun decide(letterId: String, status: String, note: String?): Result<DecideExcuseResultDto> {
        if (role !in reviewerRoles) return Result.failure(ExcusesFailure.Forbidden)
        if (letterId.isBlank() || status !in setOf("APPROVED", "REJECTED")) {
            return Result.failure(ExcusesFailure.InvalidInput)
        }
        val body = DecideExcuseRequestDto(status, note?.trim()?.takeIf(String::isNotBlank))
        return request { token, campus -> api.decide(token, campus, letterId, body).checked() }
    }

    private suspend fun <T> request(block: suspend (String, String) -> Result<T>): Result<T> {
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(ExcusesFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(ExcusesFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
        catch (_: IOException) { Result.failure(ExcusesFailure.NetworkUnavailable) }
        catch (_: Exception) { Result.failure(ExcusesFailure.Unexpected) }
    }

    private fun <T> Response<T>.checked(): Result<T> {
        if (!isSuccessful) return Result.failure(when (code()) {
            400 -> ExcusesFailure.InvalidInput
            401 -> ExcusesFailure.SessionExpired
            403 -> ExcusesFailure.Forbidden
            404 -> ExcusesFailure.NotFound
            409 -> ExcusesFailure.Conflict
            429 -> ExcusesFailure.TooManyRequests
            in 500..599 -> ExcusesFailure.ServiceUnavailable
            else -> ExcusesFailure.RequestRejected
        })
        return body()?.let { Result.success(it) } ?: Result.failure(ExcusesFailure.InvalidResponse)
    }
}

sealed class ExcusesFailure(message: String) : Exception(message) {
    data object CampusContextRequired : ExcusesFailure("Your account does not have a campus context.")
    data object SessionUnavailable : ExcusesFailure("Your sign-in session is unavailable. Sign in again.")
    data object SessionExpired : ExcusesFailure("Your session has expired. Sign in again.")
    data object Forbidden : ExcusesFailure("Your school role is not allowed to access this excuse letter action.")
    data object InvalidInput : ExcusesFailure("Check the selected learner, date and reason, then try again.")
    data object NotFound : ExcusesFailure("The excuse letter or linked learner could not be found.")
    data object Conflict : ExcusesFailure("This excuse letter has already been reviewed or a request for this date is pending.")
    data object TooManyRequests : ExcusesFailure("Please wait before trying again.")
    data object ServiceUnavailable : ExcusesFailure("The school excuse-letter service is temporarily unavailable.")
    data object NetworkUnavailable : ExcusesFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : ExcusesFailure("The school service returned an invalid excuse-letter response.")
    data object RequestRejected : ExcusesFailure("The request could not be completed.")
    data object Unexpected : ExcusesFailure("Something went wrong while loading excuse letters.")
}
