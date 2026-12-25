package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.AuditEntry
import ph.edu.sfc.connect.domain.model.GovernedCampus
import ph.edu.sfc.connect.domain.model.NetworkSummary

interface AdminGovernanceRepository {
    suspend fun loadNetworkSummary(): Result<NetworkSummary>
    suspend fun listCampuses(): Result<List<GovernedCampus>>
    suspend fun loadCampusDetail(campusId: String): Result<GovernedCampus>
    suspend fun updateCampus(
        campusId: String,
        name: String,
        faithFormationEnabled: Boolean,
        levelTypes: List<String>
    ): Result<GovernedCampus>
    suspend fun listAudit(
        query: String? = null,
        entity: String? = null,
        action: String? = null,
        campusId: String? = null,
        limit: Int = 200
    ): Result<List<AuditEntry>>
    suspend fun exportAuditCsv(
        query: String? = null,
        entity: String? = null,
        action: String? = null,
        campusId: String? = null
    ): Result<String>
}
