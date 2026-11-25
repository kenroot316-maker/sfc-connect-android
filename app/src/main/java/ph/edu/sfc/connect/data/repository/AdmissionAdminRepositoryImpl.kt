package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.admissions.AdmissionsAdminApi
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.AdmissionApplicationDetail
import ph.edu.sfc.connect.domain.model.AdmissionApplicationPage
import ph.edu.sfc.connect.domain.model.AdmissionRequirementAdmin
import ph.edu.sfc.connect.domain.model.AdmissionWindowAdmin
import ph.edu.sfc.connect.domain.repository.AdmissionAdminRepository
import retrofit2.Response

class AdmissionAdminRepositoryImpl(
    private val api: AdmissionsAdminApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : AdmissionAdminRepository {
    private val permitted = canReadAdmissionsRole(role)

    override suspend fun windows(): Result<List<AdmissionWindowAdmin>> =
        request { bearer, campus ->
            api.windows(bearer, campus).checked { rows -> rows.map { it.toDomain() } }
        }

    override suspend fun applications(
        status: String?,
        levelType: String?,
        applicantType: String?,
        documents: String?,
        query: String?,
        take: Int,
        skip: Int
    ): Result<AdmissionApplicationPage> = request { bearer, campus ->
        api.applications(
            bearer, campus, status.clean(), levelType.clean(), applicantType.clean(),
            documents.clean(), query.clean(), take.coerceIn(1, 200), skip.coerceAtLeast(0)
        ).checked { it.toDomain() }
    }

    override suspend fun detail(applicationId: String): Result<AdmissionApplicationDetail> {
        if (applicationId.isBlank()) return Result.failure(AdmissionAdminFailure.InvalidRequest)
        return request { bearer, campus ->
            api.applicationDetail(bearer, campus, applicationId).checked { it.toDomain() }
        }
    }

    override suspend fun requirements(windowId: String): Result<List<AdmissionRequirementAdmin>> {
        if (windowId.isBlank()) return Result.failure(AdmissionAdminFailure.InvalidRequest)
        return request { bearer, campus ->
            api.requirements(bearer, campus, windowId).checked { rows -> rows.map { it.toDomain() } }
        }
    }

    private suspend fun <T> request(
        block: suspend (String, String) -> Result<T>
    ): Result<T> {
        if (!permitted) return Result.failure(AdmissionAdminFailure.Forbidden)
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(AdmissionAdminFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(AdmissionAdminFailure.SessionUnavailable)
        return try {
            block("Bearer $token", campus)
        } catch (_: IOException) {
            Result.failure(AdmissionAdminFailure.NetworkUnavailable)
        } catch (_: Exception) {
            Result.failure(AdmissionAdminFailure.Unexpected)
        }
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            401 -> AdmissionAdminFailure.SessionExpired
            403 -> AdmissionAdminFailure.Forbidden
            404 -> AdmissionAdminFailure.NotFound
            429 -> AdmissionAdminFailure.TooManyRequests
            in 500..599 -> AdmissionAdminFailure.ServiceUnavailable
            else -> AdmissionAdminFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(AdmissionAdminFailure.InvalidResponse)
        return Result.success(map(body))
    }
}

private fun String?.clean(): String? = this?.trim()?.takeIf(String::isNotEmpty)

internal fun canReadAdmissionsRole(role: String): Boolean = role in setOf(
    "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN"
)

sealed class AdmissionAdminFailure(message: String) : Exception(message) {
    data object CampusContextRequired : AdmissionAdminFailure("A campus account is required for the admissions desk.")
    data object SessionUnavailable : AdmissionAdminFailure("Your session is unavailable. Sign in again.")
    data object SessionExpired : AdmissionAdminFailure("Your session has expired. Sign in again.")
    data object Forbidden : AdmissionAdminFailure("Your account is not permitted to view the admissions desk.")
    data object NotFound : AdmissionAdminFailure("The requested admissions record was not found.")
    data object TooManyRequests : AdmissionAdminFailure("Please wait before trying again.")
    data object ServiceUnavailable : AdmissionAdminFailure("The admissions service is temporarily unavailable.")
    data object NetworkUnavailable : AdmissionAdminFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : AdmissionAdminFailure("The admissions service returned an invalid response.")
    data object RequestRejected : AdmissionAdminFailure("The request could not be completed.")
    data object InvalidRequest : AdmissionAdminFailure("A valid admissions record is required.")
    data object Unexpected : AdmissionAdminFailure("Something went wrong. Please try again.")
}
