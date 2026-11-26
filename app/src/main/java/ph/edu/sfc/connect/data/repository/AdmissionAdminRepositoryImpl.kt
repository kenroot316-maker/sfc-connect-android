package ph.edu.sfc.connect.data.repository

import java.io.IOException
import kotlinx.coroutines.CancellationException
import ph.edu.sfc.connect.data.remote.admissions.AdmissionsAdminApi
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.AdmissionApplicationDetail
import ph.edu.sfc.connect.domain.model.AdmissionApplicationPage
import ph.edu.sfc.connect.domain.model.AdmissionRequirementAdmin
import ph.edu.sfc.connect.domain.model.AdmissionWindowAdmin
import ph.edu.sfc.connect.domain.model.AdmissionDecisionOutcome
import ph.edu.sfc.connect.domain.model.AdmissionDocumentStatusChange
import ph.edu.sfc.connect.domain.model.AdmissionCampusCodeRotation
import ph.edu.sfc.connect.domain.model.AdmissionRequirementDraft
import ph.edu.sfc.connect.domain.model.AdmissionRequirementChanges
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

    override suspend fun decide(
        applicationId: String,
        action: String,
        reason: String?,
        note: String?,
        requirementCodes: List<String>?,
        dueAt: String?
    ): Result<AdmissionDecisionOutcome> = request(write = true) { bearer, campus ->
        if (applicationId.isBlank() || action !in setOf("ACCEPT", "WAITLIST", "REJECT", "REQUEST_DOCS")) {
            return@request Result.failure(AdmissionAdminFailure.InvalidRequest)
        }
        if (action == "REJECT" && reason.isNullOrBlank()) {
            return@request Result.failure(AdmissionAdminFailure.InvalidRequest)
        }
        val body = AdmissionDecisionRequestDto(
            action = action,
            reason = reason?.trim()?.takeIf(String::isNotBlank),
            note = note?.trim()?.takeIf(String::isNotBlank),
            requirementCodes = requirementCodes?.distinct()?.takeIf { it.isNotEmpty() },
            dueAt = dueAt?.trim()?.takeIf(String::isNotBlank)
        )
        api.decide(bearer, campus, applicationId, body).checked { it.toDomain() }
    }

    override suspend fun reopen(applicationId: String, reason: String): Result<String> =
        request(write = true) { bearer, campus ->
            if (applicationId.isBlank() || reason.isBlank()) {
                return@request Result.failure(AdmissionAdminFailure.InvalidRequest)
            }
            api.reopen(bearer, campus, applicationId, AdmissionReopenRequestDto(reason.trim()))
                .checked { it.status }
        }

    override suspend fun setDocumentStatus(
        applicationId: String,
        documentId: String,
        status: String,
        note: String?
    ): Result<AdmissionDocumentStatusChange> = request(write = true) { bearer, campus ->
        if (applicationId.isBlank() || documentId.isBlank() ||
            status !in setOf("UPLOADED", "REJECTED", "WAIVED", "EXPECTED") ||
            (status == "REJECTED" && note.isNullOrBlank())
        ) return@request Result.failure(AdmissionAdminFailure.InvalidRequest)
        api.setDocumentStatus(
            bearer, campus, applicationId, documentId,
            AdmissionDocumentStatusRequestDto(status, note?.trim()?.takeIf(String::isNotBlank))
        ).checked { it.toDomain() }
    }

    override suspend fun createRequirement(
        windowId: String,
        draft: AdmissionRequirementDraft
    ): Result<AdmissionRequirementAdmin> = request(write = true) { bearer, campus ->
        if (windowId.isBlank() || draft.code.isBlank() || draft.label.isBlank() ||
            draft.mode !in setOf("UPLOAD", "DECLARE", "SCHOOL_REQUESTS")
        ) return@request Result.failure(AdmissionAdminFailure.InvalidRequest)
        api.createRequirement(
            bearer, campus, windowId,
            AdmissionCreateRequirementRequestDto(
                code = draft.code.trim(),
                label = draft.label.trim(),
                description = draft.description?.trim()?.takeIf(String::isNotBlank),
                mode = draft.mode,
                required = draft.required,
                levelTypes = draft.levelTypes.distinct(),
                applicantTypes = draft.applicantTypes.distinct(),
                guidance = draft.guidance?.trim()?.takeIf(String::isNotBlank),
                order = draft.order.coerceAtLeast(0)
            )
        ).checked { it.toDomain() }
    }

    override suspend fun updateRequirement(
        requirementId: String,
        changes: AdmissionRequirementChanges
    ): Result<AdmissionRequirementAdmin> = request(write = true) { bearer, campus ->
        if (requirementId.isBlank()) return@request Result.failure(AdmissionAdminFailure.InvalidRequest)
        if (changes.mode != null && changes.mode !in setOf("UPLOAD", "DECLARE", "SCHOOL_REQUESTS")) {
            return@request Result.failure(AdmissionAdminFailure.InvalidRequest)
        }
        api.updateRequirement(
            bearer, campus, requirementId,
            AdmissionUpdateRequirementRequestDto(
                label = changes.label?.trim()?.takeIf(String::isNotBlank),
                description = changes.description,
                mode = changes.mode,
                required = changes.required,
                levelTypes = changes.levelTypes?.distinct(),
                applicantTypes = changes.applicantTypes?.distinct(),
                guidance = changes.guidance,
                order = changes.order?.coerceAtLeast(0)
            )
        ).checked { it.toDomain() }
    }

    override suspend fun deleteRequirement(requirementId: String): Result<Unit> =
        request(write = true) { bearer, campus ->
            if (requirementId.isBlank()) return@request Result.failure(AdmissionAdminFailure.InvalidRequest)
            api.deleteRequirement(bearer, campus, requirementId).checked { Unit }
        }

    override suspend fun rotateCampusCode(): Result<AdmissionCampusCodeRotation> =
        request(write = true) { bearer, campus ->
            api.rotateCampusCode(bearer, campus).checked { it.toDomain() }
        }

    private suspend fun <T> request(
        write: Boolean = false,
        block: suspend (String, String) -> Result<T>
    ): Result<T> {
        if (!permitted || (write && !canWriteAdmissionsRole(role))) return Result.failure(AdmissionAdminFailure.Forbidden)
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(AdmissionAdminFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(AdmissionAdminFailure.SessionUnavailable)
        return try {
            block("Bearer $token", campus)
        } catch (cancelled: CancellationException) {\n            throw cancelled\n        } catch (_: IOException) {
            Result.failure(AdmissionAdminFailure.NetworkUnavailable)
        } catch (_: Exception) {
            Result.failure(AdmissionAdminFailure.Unexpected)
        }
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            401 -> AdmissionAdminFailure.SessionExpired
            403 -> AdmissionAdminFailure.Forbidden
            404 -> AdmissionAdminFailure.NotFound\n            409 -> AdmissionAdminFailure.Conflict
            429 -> AdmissionAdminFailure.TooManyRequests
            in 500..599 -> AdmissionAdminFailure.ServiceUnavailable
            else -> AdmissionAdminFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(AdmissionAdminFailure.InvalidResponse)
        return Result.success(map(body))
    }
}

private fun String?.clean(): String? = this?.trim()?.takeIf(String::isNotEmpty)

internal fun canWriteAdmissionsRole(role: String): Boolean = role in setOf(\n    "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR"\n)\n\ninternal fun canReadAdmissionsRole(role: String): Boolean = role in setOf(
    "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN"
)

sealed class AdmissionAdminFailure(message: String) : Exception(message) {
    data object CampusContextRequired : AdmissionAdminFailure("A campus account is required for the admissions desk.")
    data object SessionUnavailable : AdmissionAdminFailure("Your session is unavailable. Sign in again.")
    data object SessionExpired : AdmissionAdminFailure("Your session has expired. Sign in again.")
    data object Forbidden : AdmissionAdminFailure("Your account is not permitted to view the admissions desk.")
    data object NotFound : AdmissionAdminFailure("The requested admissions record was not found.")\n    data object Conflict : AdmissionAdminFailure("This admissions action conflicts with the current application or checklist state.")
    data object TooManyRequests : AdmissionAdminFailure("Please wait before trying again.")
    data object ServiceUnavailable : AdmissionAdminFailure("The admissions service is temporarily unavailable.")
    data object NetworkUnavailable : AdmissionAdminFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : AdmissionAdminFailure("The admissions service returned an invalid response.")
    data object RequestRejected : AdmissionAdminFailure("The request could not be completed.")
    data object InvalidRequest : AdmissionAdminFailure("A valid admissions record is required.")
    data object Unexpected : AdmissionAdminFailure("Something went wrong. Please try again.")
}
