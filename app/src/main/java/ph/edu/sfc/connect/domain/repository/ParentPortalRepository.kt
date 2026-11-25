package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.ParentChildDetail
import ph.edu.sfc.connect.domain.model.ParentChildSummary

interface ParentPortalRepository {
    suspend fun loadChildren(): Result<List<ParentChildSummary>>
    suspend fun loadChild(childId: String): Result<ParentChildDetail>
}
