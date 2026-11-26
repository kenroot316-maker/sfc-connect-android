package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.FinanceAgingReport
import ph.edu.sfc.connect.domain.model.FinanceCollectionsReport
import ph.edu.sfc.connect.domain.model.FinanceOverview
import ph.edu.sfc.connect.domain.model.StudentFinanceStatement

interface FinanceRepository {
    suspend fun loadOverview(day: String? = null): Result<FinanceOverview>
    suspend fun loadStatement(studentId: String): Result<StudentFinanceStatement>
    suspend fun loadCollections(day: String? = null, orFrom: String? = null, orTo: String? = null): Result<FinanceCollectionsReport>
    suspend fun loadAging(): Result<FinanceAgingReport>
}
