package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.*

interface FinanceRepository {
    suspend fun loadOverview(day: String? = null): Result<FinanceOverview>
    suspend fun loadStatement(studentId: String): Result<StudentFinanceStatement>
    suspend fun loadCollections(day: String? = null, orFrom: String? = null, orTo: String? = null): Result<FinanceCollectionsReport>
    suspend fun loadAging(): Result<FinanceAgingReport>

    suspend fun loadFinanceStudents(query: String? = null): Result<List<FinanceStudentOption>>
    suspend fun loadFeeItems(activeOnly: Boolean? = null): Result<List<FinanceFeeItem>>
    suspend fun saveFeeItem(id: String?, input: FinanceFeeItemInput): Result<FinanceFeeItem>
    suspend fun loadAcademicYears(): Result<FinanceAcademicYearCatalog>
    suspend fun loadFinanceSections(academicYearId: String): Result<List<FinanceSectionOption>>
    suspend fun createAssessment(input: FinanceCreateAssessmentInput): Result<FinanceAssessmentCreated>
    suspend fun previewBulkAssessment(input: FinanceBulkAssessmentInput): Result<FinanceBulkAssessmentPreview>
    suspend fun createBulkAssessment(input: FinanceBulkAssessmentInput): Result<FinanceBulkAssessmentResult>
    suspend fun loadAssessments(studentId: String): Result<List<FinanceAssessmentOption>>
    suspend fun loadPayments(status: String? = null): Result<List<FinancePaymentRecord>>
    suspend fun recordPayment(input: FinancePaymentInput): Result<FinanceRecordedReceipt>
    suspend fun confirmPayment(paymentId: String): Result<Unit>
    suspend fun initiatePortalDemoPayment(input: FinancePortalPaymentInput): Result<FinancePortalPayment> =
        Result.failure(UnsupportedOperationException("Portal demo payments are not configured in this repository."))
    suspend fun confirmPortalDemoPayment(paymentId: String): Result<FinancePortalPayment> =
        Result.failure(UnsupportedOperationException("Portal demo payments are not configured in this repository."))
    suspend fun refundPayment(paymentId: String, note: String): Result<Unit>
    suspend fun voidPayment(paymentId: String, reason: String): Result<Unit>
}
