package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.admissions.AdmissionsApi
import ph.edu.sfc.connect.data.remote.admissions.ApplicantStatusLookupRequest
import okhttp3.BufferedSink
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import ph.edu.sfc.connect.domain.model.AdmissionDocument
import ph.edu.sfc.connect.data.remote.admissions.CreateApplicantDraftRequest
import ph.edu.sfc.connect.data.remote.admissions.PatchApplicantDraftRequest
import ph.edu.sfc.connect.data.remote.admissions.ApplicantDraftValuesDto
import ph.edu.sfc.connect.data.security.ApplicantCredentialStore
import ph.edu.sfc.connect.domain.model.AdmissionLanding
import ph.edu.sfc.connect.domain.model.AdmissionStatus
import ph.edu.sfc.connect.domain.model.ApplicantCredential
import ph.edu.sfc.connect.domain.model.ApplicantCredentialKind
import ph.edu.sfc.connect.domain.model.ApplicantDraft
import ph.edu.sfc.connect.domain.model.ApplicantDraftValues
import ph.edu.sfc.connect.domain.repository.ApplicantAdmissionsRepository
import ph.edu.sfc.connect.domain.repository.ApplicantDraftStart
import ph.edu.sfc.connect.domain.validation.ApplicantDocumentValidator
import retrofit2.Response

class ApplicantAdmissionsRepositoryImpl(
    private val api: AdmissionsApi,
    private val credentialStore: ApplicantCredentialStore
) : ApplicantAdmissionsRepository {

    override suspend fun resolveCampus(campusCode: String): Result<AdmissionLanding> {
        val code = campusCode.trim()
        if (code.isEmpty()) return Result.failure(ApplicantAdmissionsFailure.InvalidInput)
        return request { api.resolveCampus(code).checked { it.toDomain() } }
    }

    override suspend fun startApplication(campusCode: String): Result<ApplicantDraftStart> {
        val code = campusCode.trim()
        if (code.isEmpty()) return Result.failure(ApplicantAdmissionsFailure.InvalidInput)
        return request {
            api.createDraft(CreateApplicantDraftRequest(code)).checked { body ->
                credentialStore.write(
                    ApplicantCredential(body.reference, code, body.draftToken, ApplicantCredentialKind.DRAFT)
                )
                ApplicantDraftStart(body.reference, body.draftToken, body.status)
            }
        }
    }

    override suspend fun resumeSavedDraft(): Result<ApplicantDraft> {
        val credential = credentialStore.read()
            ?: return Result.failure(ApplicantAdmissionsFailure.NoSavedAccess)
        if (credential.kind != ApplicantCredentialKind.DRAFT) {
            return Result.failure(ApplicantAdmissionsFailure.NoSavedDraft)
        }
        return request {
            api.draft(credential.reference, credential.secret).checked { it.toDomain() }
        }
    }

    override suspend fun saveDraft(values: ApplicantDraftValues): Result<ApplicantDraft> {
        val credential = credentialStore.read()
            ?: return Result.failure(ApplicantAdmissionsFailure.NoSavedAccess)
        if (credential.kind != ApplicantCredentialKind.DRAFT) {
            return Result.failure(ApplicantAdmissionsFailure.NoSavedDraft)
        }
        return request {
            api.saveDraft(
                credential.reference,
                credential.secret,
                PatchApplicantDraftRequest(values.toDto())
            ).checked { it.toDomain() }
        }
    }

    override suspend fun checkSavedStatus(): Result<AdmissionStatus> {
        val credential = credentialStore.read()
            ?: return Result.failure(ApplicantAdmissionsFailure.NoSavedAccess)
        if (credential.kind != ApplicantCredentialKind.TRACKING) {
            return Result.failure(ApplicantAdmissionsFailure.NoSavedTrackingCode)
        }
        return checkStatus(credential.reference, credential.secret)
    }

    override suspend fun refreshDocumentChecklist(): Result<List<AdmissionDocument>> {
        val credential = credentialStore.read()
            ?: return Result.failure(ApplicantAdmissionsFailure.NoSavedAccess)
        return when (credential.kind) {
            ApplicantCredentialKind.DRAFT -> resumeSavedDraft().map { it.documents }
            ApplicantCredentialKind.TRACKING -> checkSavedStatus().map { it.documents }
        }
    }

    override suspend fun checkStatus(reference: String, trackingCode: String): Result<AdmissionStatus> {
        if (reference.isBlank() || trackingCode.isBlank()) {
            return Result.failure(ApplicantAdmissionsFailure.InvalidInput)
        }
        return request {
            val lookup = api.lookup(ApplicantStatusLookupRequest(reference.trim(), trackingCode.trim()))
                .checked { it }
            lookup.fold(
                onSuccess = { verified ->
                    api.status(verified.reference, trackingCode.trim()).checked { it.toDomain() }.onSuccess {
                    credentialStore.write(
                        ApplicantCredential(reference.trim(), "", trackingCode.trim(), ApplicantCredentialKind.TRACKING)
                    )
                }
                },
                onFailure = { Result.failure(it) }
            )
        }
    }

    override suspend fun uploadDocument(
        requirementCode: String,
        fileName: String,
        contentType: String,
        bytes: ByteArray,
        onProgress: (sentBytes: Long, totalBytes: Long) -> Unit
    ): Result<AdmissionDocument> {
        try {
            if (requirementCode.isBlank() || fileName.isBlank() || bytes.isEmpty()) {
                return Result.failure(ApplicantAdmissionsFailure.InvalidInput)
            }
            if (bytes.size > MAX_APPLICANT_DOCUMENT_BYTES) {
                return Result.failure(ApplicantAdmissionsFailure.FileTooLarge)
            }

            val validated = try {
                ApplicantDocumentValidator.validate(fileName, bytes)
            } catch (_: IllegalArgumentException) {
                return Result.failure(
                    if (bytes.size > MAX_APPLICANT_DOCUMENT_BYTES) {
                        ApplicantAdmissionsFailure.FileTooLarge
                    } else {
                        ApplicantAdmissionsFailure.UnsupportedFile
                    }
                )
            }
            val actualType = contentType.toMediaTypeOrNull()
            if (validated.contentType != contentType || actualType == null) {
                return Result.failure(ApplicantAdmissionsFailure.UnsupportedFile)
            }

            val credential = credentialStore.read()
                ?: return Result.failure(ApplicantAdmissionsFailure.NoSavedAccess)
            val draftToken = credential.secret.takeIf {
                credential.kind == ApplicantCredentialKind.DRAFT
            }
            val trackingCode = credential.secret.takeIf {
                credential.kind == ApplicantCredentialKind.TRACKING
            }
            if (draftToken == null && trackingCode == null) {
                return Result.failure(ApplicantAdmissionsFailure.NoSavedAccess)
            }

            val requestBody = ProgressRequestBody(bytes, actualType, onProgress)
            val part = MultipartBody.Part.createFormData("file", validated.fileName, requestBody)
            val result = request {
                api.uploadDocument(
                    credential.reference,
                    requirementCode,
                    draftToken,
                    trackingCode,
                    part
                ).checked { it.document.toDomain() }
            }
            return result.fold(
                onSuccess = { Result.success(it) },
                onFailure = { error ->
                    if (error is ApplicantAdmissionsFailure.NetworkUnavailable ||
                        error is ApplicantAdmissionsFailure.ServiceUnavailable ||
                        error is ApplicantAdmissionsFailure.Unexpected) {
                        Result.failure(ApplicantAdmissionsFailure.UploadOutcomeUnknown)
                    } else {
                        Result.failure(error)
                    }
                }
            )
        } finally {
            // The selected document is kept in memory only for this request.
            // Clear the caller-owned byte array after the call completes.
            bytes.fill(0)
        }
    }

    override suspend fun deferDocument(requirementCode: String): Result<AdmissionDocument> =
        documentAction(requirementCode) { credential, draftToken, trackingCode ->
            api.deferDocument(credential.reference, requirementCode, draftToken, trackingCode)
                .checked { it.document.toDomain() }
        }

    override suspend fun declareDocument(requirementCode: String): Result<AdmissionDocument> =
        documentAction(requirementCode) { credential, draftToken, trackingCode ->
            api.declareDocument(credential.reference, requirementCode, draftToken, trackingCode)
                .checked { it.document.toDomain() }
        }

    private suspend fun documentAction(
        requirementCode: String,
        action: suspend (
            ApplicantCredential,
            String?,
            String?
        ) -> Result<AdmissionDocument>
    ): Result<AdmissionDocument> {
        if (requirementCode.isBlank()) return Result.failure(ApplicantAdmissionsFailure.InvalidInput)
        val credential = credentialStore.read()
            ?: return Result.failure(ApplicantAdmissionsFailure.NoSavedAccess)
        val draftToken = credential.secret.takeIf {
            credential.kind == ApplicantCredentialKind.DRAFT
        }
        val trackingCode = credential.secret.takeIf {
            credential.kind == ApplicantCredentialKind.TRACKING
        }
        return request { action(credential, draftToken, trackingCode) }
    }

    /**
     * Submit is deliberately not exposed through this repository milestone.
     * The server returns the tracking code only once and currently mints its
     * idempotency key server-side per request. A safe mobile retry/recovery
     * contract needs to be resolved before enabling this one-way operation.
     */
    private fun ApplicantDraftValues.toDto() = ApplicantDraftValuesDto(
        applicantType, levelType, gradeLevel, program, track, alternateProgram, department,
        priorStrand, firstName, lastName, middleName, sex, birthDate, birthPlace,
        nationality, religion, lrn, addressStreet, addressBarangay, addressCity,
        addressProvince, guardianName, guardianRelation, guardianPhone, guardianEmail,
        previousSchool, previousSchoolAddress, lastGradeCompleted
    )

    private suspend fun <T> request(block: suspend () -> Result<T>): Result<T> = try {
        block()
    } catch (_: IOException) {
        Result.failure(ApplicantAdmissionsFailure.NetworkUnavailable)
    } catch (_: Exception) {
        Result.failure(ApplicantAdmissionsFailure.Unexpected)
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            404 -> ApplicantAdmissionsFailure.NotFound
            409 -> ApplicantAdmissionsFailure.Conflict
            413 -> ApplicantAdmissionsFailure.FileTooLarge
            415 -> ApplicantAdmissionsFailure.UnsupportedFile
            429 -> ApplicantAdmissionsFailure.TooManyRequests
            in 500..599 -> ApplicantAdmissionsFailure.ServiceUnavailable
            else -> ApplicantAdmissionsFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(ApplicantAdmissionsFailure.InvalidResponse)
        return Result.success(map(body))
    }
}

private const val MAX_APPLICANT_DOCUMENT_BYTES = 5 * 1024 * 1024

sealed class ApplicantAdmissionsFailure(message: String) : Exception(message) {
    data object InvalidInput : ApplicantAdmissionsFailure("Enter the required admission details.")
    data object NoSavedAccess : ApplicantAdmissionsFailure("No saved applicant access is available on this device.")
    data object NoSavedDraft : ApplicantAdmissionsFailure("There is no saved draft access on this device.")
    data object NoSavedTrackingCode : ApplicantAdmissionsFailure("There is no saved tracking code on this device.")
    data object NotFound : ApplicantAdmissionsFailure("The details could not be verified. Check them and try again.")
    data object Conflict : ApplicantAdmissionsFailure("This application can no longer be changed in its current state.")
    data object FileTooLarge : ApplicantAdmissionsFailure("The document exceeds the allowed file size.")
    data object UnsupportedFile : ApplicantAdmissionsFailure("This document type is not supported.")
    data object TooManyRequests : ApplicantAdmissionsFailure("Too many attempts. Please wait and try again.")
    data object ServiceUnavailable : ApplicantAdmissionsFailure("The admissions service is temporarily unavailable.")
    data object NetworkUnavailable : ApplicantAdmissionsFailure("Unable to connect. Check your internet connection.")
    data object UploadOutcomeUnknown : ApplicantAdmissionsFailure("The upload could not be confirmed because the response was interrupted or the service failed. Resume the draft or refresh application status before trying again to avoid a duplicate upload.")
    data object InvalidResponse : ApplicantAdmissionsFailure("The admissions service returned an invalid response.")
    data object RequestRejected : ApplicantAdmissionsFailure("The request could not be completed.")
    data object Unexpected : ApplicantAdmissionsFailure("Something went wrong. Please try again.")
}


/**
 * Streams a bounded in-memory document through OkHttp while reporting bytes
 * written to the request sink. This is transport progress, not a server-side
 * receipt acknowledgement; the API response remains the success signal.
 */
private class ProgressRequestBody(
    private val content: ByteArray,
    private val mediaType: MediaType,
    private val onProgress: (sentBytes: Long, totalBytes: Long) -> Unit
) : RequestBody() {
    override fun contentType(): MediaType = mediaType

    override fun contentLength(): Long = content.size.toLong()

    override fun writeTo(sink: BufferedSink) {
        val total = content.size
        var offset = 0
        onProgress(0L, total.toLong())
        while (offset < total) {
            val count = minOf(64 * 1024, total - offset)
            sink.write(content, offset, count)
            offset += count
            onProgress(offset.toLong(), total.toLong())
        }
    }
}
