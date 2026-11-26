package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.FaithFormationEvent
import ph.edu.sfc.connect.domain.model.FaithFormationOverview

interface FaithFormationRepository {
    suspend fun loadOverview(): Result<FaithFormationOverview>
    suspend fun loadEvents(): Result<List<FaithFormationEvent>>
}
