package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.AuditFilters
import ph.edu.sfc.connect.domain.model.AuditRecord

interface AuditRepository {
    suspend fun load(filters: AuditFilters = AuditFilters(), limit: Int = 200): Result<List<AuditRecord>>
}
