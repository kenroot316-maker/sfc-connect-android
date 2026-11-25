package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.ElectionAdminOverview
import ph.edu.sfc.connect.domain.model.ElectionAdminSummary
import ph.edu.sfc.connect.domain.model.ElectionAuditOverview
import ph.edu.sfc.connect.domain.model.ElectionRollOverview

interface ElectionAdminRepository {
    suspend fun list(): Result<List<ElectionAdminSummary>>
    suspend fun detail(id: String): Result<ElectionAdminOverview>
    suspend fun roll(id: String): Result<ElectionRollOverview>
    suspend fun audit(id: String): Result<ElectionAuditOverview>
    suspend fun lifecycle(id: String, action: String): Result<ElectionAdminOverview>
}
