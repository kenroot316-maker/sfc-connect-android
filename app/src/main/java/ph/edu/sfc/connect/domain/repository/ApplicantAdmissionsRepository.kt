package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.AdmissionLanding
import ph.edu.sfc.connect.domain.model.AdmissionDocument
import ph.edu.sfc.connect.domain.model.AdmissionStatus
import ph.edu.sfc.connect.domain.model.ApplicantDraft
import ph.edu.sfc.connect.domain.model.ApplicantDraftValues

interface ApplicantAdmissionsRepository {
    suspend fun resolveCampus(campusCode: String): Result<AdmissionLanding>
    suspend fun startApplication(campusCode: String): Result<ApplicantDraftStart>
    suspend fun resumeSavedDraft(): Result<ApplicantDraft>
    suspend fun saveDraft(values: ApplicantDraftValues): Result<ApplicantDraft>
    suspend fun checkSavedStatus(): Result<AdmissionStatus>
    suspend fun refreshDocumentChecklist(): Result<List<AdmissionDocument>>
    suspend fun checkStatus(reference: String, trackingCode: String): Result<AdmissionStatus>
    suspend fun uploadDocument(
        requirementCode: String,
        fileName: String,
        contentType: String,
        bytes: ByteArray,
        onProgress: (sentBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): Result<AdmissionDocument>
    suspend fun deferDocument(requirementCode: String): Result<AdmissionDocument>
    suspend fun declareDocument(requirementCode: String): Result<AdmissionDocument>
}

data class ApplicantDraftStart(
    val reference: String,
    val draftToken: String,
    val status: String
)
