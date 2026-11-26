package ph.edu.sfc.connect.data.repository

import com.google.gson.JsonObject
import java.io.IOException
import ph.edu.sfc.connect.data.remote.grading.*
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.repository.GradeEntry
import ph.edu.sfc.connect.domain.repository.GradingRepository
import retrofit2.Response

class GradingRepositoryImpl(
    private val api: GradingApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : GradingRepository {
    private val canWrite = role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "FACULTY")
    private val canRead = canWrite || role in setOf("PRINCIPAL", "DEAN")

    override suspend fun sheet(loadId: String): Result<GradeSheetDto> {
        if (!canRead) return Result.failure(GradingFailure.Forbidden)
        return request { token, campus -> api.sheet(token, campus, loadId).checked() }
    }

    override suspend fun saveScores(loadId: String, entries: List<GradeEntry>): Result<SaveScoresResultDto> {
        if (!canWrite) return Result.failure(GradingFailure.Forbidden)
        if (entries.isEmpty()) return Result.failure(GradingFailure.NoChanges)
        val payload = SaveScoresRequestDto(loadId, entries.map {
            GradeScoreEntryDto(it.enrollmentId, it.component, it.rawScore, it.baseScore)
        })
        return request { token, campus -> api.saveScores(token, campus, payload).checked() }
    }

    override suspend fun finalize(loadId: String): Result<JsonObject> {
        if (!canWrite) return Result.failure(GradingFailure.Forbidden)
        return request { token, campus -> api.finalizeGrades(token, campus, GradeLoadRequestDto(loadId)).checked() }
    }

    private suspend fun <T> request(block: suspend (String, String) -> Result<T>): Result<T> {
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(GradingFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(GradingFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
        catch (_: IOException) { Result.failure(GradingFailure.NetworkUnavailable) }
        catch (_: Exception) { Result.failure(GradingFailure.Unexpected) }
    }

    private fun <T> Response<T>.checked(): Result<T> {
        if (!isSuccessful) return Result.failure(when (code()) {
            401 -> GradingFailure.SessionExpired
            403 -> GradingFailure.Forbidden
            404 -> GradingFailure.NoLoad
            409 -> GradingFailure.LockedOrNeedsReview
            429 -> GradingFailure.TooManyRequests
            in 500..599 -> GradingFailure.ServiceUnavailable
            else -> GradingFailure.RequestRejected
        })
        return body()?.let { Result.success(it) } ?: Result.failure(GradingFailure.InvalidResponse)
    }
}

sealed class GradingFailure(message: String) : Exception(message) {
    data object CampusContextRequired : GradingFailure("Your account does not have a campus context.")
    data object SessionUnavailable : GradingFailure("Your sign-in session is unavailable.")
    data object SessionExpired : GradingFailure("Your session has expired. Sign in again.")
    data object Forbidden : GradingFailure("You are not permitted to access this class gradebook.")
    data object NoLoad : GradingFailure("The teaching load could not be found.")
    data object LockedOrNeedsReview : GradingFailure("This class record is locked or requires an approval step.")
    data object NoChanges : GradingFailure("There are no score changes to save.")
    data object TooManyRequests : GradingFailure("Please wait before trying again.")
    data object ServiceUnavailable : GradingFailure("The grading service is temporarily unavailable.")
    data object NetworkUnavailable : GradingFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : GradingFailure("The school service returned an invalid gradebook response.")
    data object RequestRejected : GradingFailure("The gradebook request was rejected.")
    data object Unexpected : GradingFailure("Something went wrong while loading the gradebook.")
}
