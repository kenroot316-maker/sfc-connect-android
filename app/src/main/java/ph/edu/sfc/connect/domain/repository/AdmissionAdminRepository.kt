package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.AdmissionApplicationDetail
import ph.edu.sfc.connect.domain.model.AdmissionApplicationPage
import ph.edu.sfc.connect.domain.model.AdmissionRequirementAdmin
import ph.edu.sfc.connect.domain.model.AdmissionWindowAdmin
import ph.edu.sfc.connect.domain.model.AdmissionDecisionOutcome
import ph.edu.sfc.connect.domain.model.AdmissionDocumentStatusChange
import ph.edu.sfc.connect.domain.model.AdmissionCampusCodeRotation
import ph.edu.sfc.connect.domain.model.AdmissionRequirementDraft
import ph.edu.sfc.connect.domain.model.AdmissionRequirementChanges

interface AdmissionAdminRepository {
    suspend fun windows(): Result<List<AdmissionWindowAdmin>>
    suspend fun applications(
        status: String? = null,
        levelType: String? = null,
        applicantType: String? = null,
        documents: String? = null,
        query: String? = null,
        take: Int = 50,
        skip: Int = 0
    ): Result<AdmissionApplicationPage>
    suspend fun detail(applicationId: String): Result<AdmissionApplicationDetail>
    suspend fun requirements(windowId: String): Result<List<AdmissionRequirementAdmin>>
    suspend fun decide(applicationId: String, action: String, reason: String? = null, note: String? = null, requirementCodes: List<String>? = null, dueAt: String? = null): Result<AdmissionDecisionOutcome>
    suspend fun reopen(applicationId: String, reason: String): Result<String>
    suspend fun setDocumentStatus(applicationId: String, documentId: String, status: String, note: String? = null): Result<AdmissionDocumentStatusChange>
    suspend fun createRequirement(windowId: String, draft: AdmissionRequirementDraft): Result<AdmissionRequirementAdmin>
    suspend fun updateRequirement(requirementId: String, changes: AdmissionRequirementChanges): Result<AdmissionRequirementAdmin>
    suspend fun deleteRequirement(requirementId: String): Result<Unit>
    suspend fun rotateCampusCode(): Result<AdmissionCampusCodeRotation>
}
