package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.ParentChildDetail
import ph.edu.sfc.connect.domain.model.ParentChildSummary
import ph.edu.sfc.connect.domain.model.ParentPayment

interface ParentPortalRepository {
    suspend fun loadChildren(): Result<List<ParentChildSummary>>
    suspend fun loadChild(childId: String): Result<ParentChildDetail>
    suspend fun initiatePayment(assessmentId: String, amount: Double, method: String): Result<ParentPayment>
    suspend fun confirmPayment(paymentId: String): Result<ParentPayment>
}
