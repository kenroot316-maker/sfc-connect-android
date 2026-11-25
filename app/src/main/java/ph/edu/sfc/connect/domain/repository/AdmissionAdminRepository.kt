package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.AdmissionApplicationDetail
import ph.edu.sfc.connect.domain.model.AdmissionApplicationPage
import ph.edu.sfc.connect.domain.model.AdmissionRequirementAdmin
import ph.edu.sfc.connect.domain.model.AdmissionWindowAdmin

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
}
