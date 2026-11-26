package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.FaithFormationEvent
import ph.edu.sfc.connect.domain.model.FaithFormationOverview
import ph.edu.sfc.connect.domain.model.FaithSacramentRecord
import ph.edu.sfc.connect.domain.model.FaithServiceHourLog

interface FaithFormationRepository {
    suspend fun loadOverview(): Result<FaithFormationOverview>
    suspend fun loadEvents(): Result<List<FaithFormationEvent>>
    suspend fun loadSacraments(): Result<List<FaithSacramentRecord>>
    suspend fun loadServiceLogs(): Result<List<FaithServiceHourLog>>
}
