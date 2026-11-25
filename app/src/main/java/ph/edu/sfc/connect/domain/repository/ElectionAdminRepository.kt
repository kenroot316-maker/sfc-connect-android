package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.ElectionAdminOverview
import ph.edu.sfc.connect.domain.model.ElectionAdminSummary
import ph.edu.sfc.connect.domain.model.ElectionAuditOverview
import ph.edu.sfc.connect.domain.model.ElectionRollOverview
import ph.edu.sfc.connect.domain.model.ElectionReportingOverview
import com.google.gson.JsonObject

interface ElectionAdminRepository {
    suspend fun list(): Result<List<ElectionAdminSummary>>
    suspend fun detail(id: String): Result<ElectionAdminOverview>
    suspend fun roll(id: String): Result<ElectionRollOverview>
    suspend fun audit(id: String): Result<ElectionAuditOverview>
    suspend fun reporting(id: String): Result<ElectionReportingOverview>
    suspend fun lifecycle(id: String, action: String): Result<ElectionAdminOverview>
    suspend fun create(body: JsonObject): Result<ElectionAdminOverview>
    suspend fun updateConfig(id: String, body: JsonObject): Result<ElectionAdminOverview>
    suspend fun addPosition(id: String, body: JsonObject): Result<Unit>
    suspend fun updatePosition(id: String, positionId: String, body: JsonObject): Result<Unit>
    suspend fun deletePosition(id: String, positionId: String): Result<Unit>
    suspend fun addCandidate(id: String, body: JsonObject): Result<Unit>
    suspend fun updateCandidate(id: String, candidateId: String, body: JsonObject): Result<Unit>
    suspend fun deleteCandidate(id: String, candidateId: String): Result<Unit>
    suspend fun addOfficer(id: String, body: JsonObject): Result<Unit>
    suspend fun removeOfficer(id: String, officerId: String): Result<Unit>
}
