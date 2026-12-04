package ph.edu.sfc.connect.ui.finance

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.FinanceRepository

@OptIn(ExperimentalCoroutinesApi::class)
class FinanceOperationsViewModelLatestRequestTest {
    private val repository = DeferredFinanceRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun lateAssessmentResponseForPreviousStudentCannotReplaceCurrentSelection() = runBlocking {
        val viewModel = FinanceOperationsViewModel(repository)

        viewModel.loadAssessments("student-old")
        viewModel.loadAssessments("student-current")

        repository.assessmentRequests.getValue("student-current").complete(
            Result.success(listOf(assessment("assessment-current", "student-current")))
        )
        repository.assessmentRequests.getValue("student-old").complete(
            Result.success(listOf(assessment("assessment-old", "student-old")))
        )

        assertEquals("student-current", viewModel.state.value.assessmentsStudentId)
        assertEquals(listOf("assessment-current"), viewModel.state.value.assessments.map { it.id })
    }

    @Test
    fun lateStatementResponseForPreviousStudentCannotReplaceCurrentSelection() = runBlocking {
        val viewModel = FinanceOperationsViewModel(repository)

        viewModel.loadStudentStatement("student-old")
        viewModel.loadStudentStatement("student-current")

        repository.statementRequests.getValue("student-current").complete(Result.success(statement("student-current")))
        repository.statementRequests.getValue("student-old").complete(Result.success(statement("student-old")))

        assertEquals("student-current", viewModel.state.value.statement?.studentId)
        assertEquals(false, viewModel.state.value.loadingStatement)
    }

    @Test
    fun closingStatementInvalidatesAnOutstandingRequest() = runBlocking {
        val viewModel = FinanceOperationsViewModel(repository)

        viewModel.loadStudentStatement("student-old")
        viewModel.clearStudentStatement()
        repository.statementRequests.getValue("student-old").complete(Result.success(statement("student-old")))

        assertNull(viewModel.state.value.statement)
        assertEquals(false, viewModel.state.value.loadingStatement)
    }

    private fun assessment(id: String, studentId: String) = FinanceAssessmentOption(
        id = id,
        studentId = studentId,
        academicYearCode = "2026-2027",
        total = 1000.0,
        outstanding = 1000.0,
        items = emptyList()
    )

    private fun statement(studentId: String) = StudentFinanceStatement(
        studentId = studentId,
        studentName = studentId,
        lrn = null,
        items = emptyList(),
        payments = emptyList(),
        totalAssessed = 0.0,
        totalPaidConfirmed = 0.0,
        totalOutstanding = 0.0,
        creditAdvance = 0.0
    )
}

private class DeferredFinanceRepository : FinanceRepository {
    val assessmentRequests = mutableMapOf<String, CompletableDeferred<Result<List<FinanceAssessmentOption>>>>()
    val statementRequests = mutableMapOf<String, CompletableDeferred<Result<StudentFinanceStatement>>>()
    val collectionRequests = mutableMapOf<String, CompletableDeferred<Result<FinanceCollectionsReport>>>()

    override suspend fun loadStatement(studentId: String): Result<StudentFinanceStatement> =
        statementRequests.getOrPut(studentId) { CompletableDeferred() }.await()

    override suspend fun loadAssessments(studentId: String): Result<List<FinanceAssessmentOption>> =
        assessmentRequests.getOrPut(studentId) { CompletableDeferred() }.await()

    private fun <T> unsupported(): Result<T> = Result.failure(UnsupportedOperationException("Not used by this test."))

    override suspend fun loadOverview(day: String?): Result<FinanceOverview> = unsupported()
    override suspend fun loadCollections(day: String?, orFrom: String?, orTo: String?): Result<FinanceCollectionsReport> =
        collectionRequests.getOrPut(day ?: "default") { CompletableDeferred() }.await()
    override suspend fun loadAging(): Result<FinanceAgingReport> = unsupported()
    override suspend fun loadFinanceStudents(query: String?): Result<List<FinanceStudentOption>> = unsupported()
    override suspend fun loadFeeItems(activeOnly: Boolean?): Result<List<FinanceFeeItem>> = unsupported()
    override suspend fun saveFeeItem(id: String?, input: FinanceFeeItemInput): Result<FinanceFeeItem> = unsupported()
    override suspend fun loadAcademicYears(): Result<FinanceAcademicYearCatalog> = unsupported()
    override suspend fun loadFinanceSections(academicYearId: String): Result<List<FinanceSectionOption>> = unsupported()
    override suspend fun createAssessment(input: FinanceCreateAssessmentInput): Result<FinanceAssessmentCreated> = unsupported()
    override suspend fun previewBulkAssessment(input: FinanceBulkAssessmentInput): Result<FinanceBulkAssessmentPreview> = unsupported()
    override suspend fun createBulkAssessment(input: FinanceBulkAssessmentInput): Result<FinanceBulkAssessmentResult> = unsupported()
    override suspend fun loadPayments(status: String?): Result<List<FinancePaymentRecord>> = unsupported()
    override suspend fun recordPayment(input: FinancePaymentInput): Result<FinanceRecordedReceipt> = unsupported()
    override suspend fun confirmPayment(paymentId: String): Result<Unit> = unsupported()
    override suspend fun refundPayment(paymentId: String, note: String): Result<Unit> = unsupported()
    override suspend fun voidPayment(paymentId: String, reason: String): Result<Unit> = unsupported()
}


@OptIn(ExperimentalCoroutinesApi::class)
class FinanceReportsViewModelLatestRequestTest {
    private val repository = DeferredFinanceRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun lateCollectionsResponseForPreviousFiltersCannotReplaceCurrentResults() = runBlocking {
        val viewModel = FinanceViewModel(repository)

        viewModel.updateCollectionDay("2026-12-01")
        viewModel.applyCollectionFilters()
        viewModel.updateCollectionDay("2026-12-02")
        viewModel.applyCollectionFilters()

        repository.collectionRequests.getValue("2026-12-02").complete(
            Result.success(collections("2026-12-02"))
        )
        repository.collectionRequests.getValue("2026-12-01").complete(
            Result.success(collections("2026-12-01"))
        )

        assertEquals("2026-12-02", viewModel.state.value.collections?.date)
        assertEquals(false, viewModel.state.value.loading)
    }

    private fun collections(day: String) = FinanceCollectionsReport(
        date = day,
        rows = emptyList(),
        totalAmount = 0.0,
        paymentCount = 0,
        byMethod = emptyMap()
    )
}
