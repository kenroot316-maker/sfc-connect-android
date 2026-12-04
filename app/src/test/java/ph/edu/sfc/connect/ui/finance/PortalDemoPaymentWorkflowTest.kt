package ph.edu.sfc.connect.ui.finance

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.FinanceRepository
import ph.edu.sfc.connect.domain.repository.ParentPortalRepository
import ph.edu.sfc.connect.domain.repository.StudentPortalRepository
import ph.edu.sfc.connect.ui.parent.ParentWorkspaceViewModel
import ph.edu.sfc.connect.ui.student.StudentWorkspaceViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class PortalDemoPaymentWorkflowTest {
    private lateinit var finance: RecordingPortalFinanceRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        finance = RecordingPortalFinanceRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun studentCanInitiateAndExplicitlyConfirmOnlyWithinOutstandingBalance() = runBlocking {
        val viewModel = StudentWorkspaceViewModel(
            repository = FakeStudentPortalRepository(),
            role = "STUDENT",
            financeRepository = finance
        )

        viewModel.refresh()
        viewModel.startPortalDemoPayment("assessment-1", 250.0, "GCASH")

        assertEquals(FinancePortalPaymentInput("assessment-1", 250.0, "GCASH"), finance.lastInitiation)
        assertEquals("PENDING", viewModel.uiState.value.portalPayment?.status)
        assertEquals(1000.0, viewModel.uiState.value.financeStatement?.totalOutstanding ?: -1.0, 0.001)

        viewModel.confirmPortalDemoPayment()

        assertEquals(1, finance.confirmCalls)
        assertEquals("CONFIRMED", viewModel.uiState.value.portalPayment?.status)
        assertEquals(750.0, viewModel.uiState.value.financeStatement?.totalOutstanding ?: -1.0, 0.001)
        assertFalse(viewModel.uiState.value.isPortalPaymentBusy)
    }

    @Test
    fun studentCannotInitiatePaymentAboveCurrentBalance() = runBlocking {
        val viewModel = StudentWorkspaceViewModel(
            repository = FakeStudentPortalRepository(),
            role = "STUDENT",
            financeRepository = finance
        )

        viewModel.refresh()
        viewModel.startPortalDemoPayment("assessment-1", 1000.01, "MAYA")

        assertEquals(null, finance.lastInitiation)
        assertTrue(viewModel.uiState.value.portalPaymentError?.contains("no longer valid") == true)
    }

    @Test
    fun parentCanPayOnlyTheSelectedLinkedChildAssessmentAndRefreshChildStatement() = runBlocking {
        val viewModel = ParentWorkspaceViewModel(
            repository = FakeParentPortalRepository(),
            role = "PARENT",
            financeRepository = finance
        )

        viewModel.refresh()
        viewModel.openChild("student-1")
        viewModel.startPortalDemoPayment("assessment-1", 400.0, "MAYA")

        assertEquals(FinancePortalPaymentInput("assessment-1", 400.0, "MAYA"), finance.lastInitiation)
        assertEquals("PENDING", viewModel.uiState.value.portalPayment?.status)

        viewModel.confirmPortalDemoPayment()

        assertEquals(1, finance.confirmCalls)
        assertEquals("CONFIRMED", viewModel.uiState.value.portalPayment?.status)
        assertEquals(600.0, viewModel.uiState.value.selectedFinanceStatement?.totalOutstanding ?: -1.0, 0.001)
        assertNotNull(viewModel.uiState.value.selectedChild)
        assertFalse(viewModel.uiState.value.isPortalPaymentBusy)
    }

    @Test
    fun nonStudentAndNonParentRolesCannotReachPortalPaymentActions() {
        val studentWorkspace = StudentWorkspaceViewModel(repository = null, role = "PARENT", financeRepository = finance)
        studentWorkspace.startPortalDemoPayment("assessment-1", 10.0, "GCASH")
        assertEquals(null, finance.lastInitiation)
        assertTrue(studentWorkspace.uiState.value.portalPaymentError?.contains("Only student") == true)

        val parentWorkspace = ParentWorkspaceViewModel(repository = null, role = "STUDENT", financeRepository = finance)
        parentWorkspace.startPortalDemoPayment("assessment-1", 10.0, "GCASH")
        assertEquals(null, finance.lastInitiation)
        assertTrue(parentWorkspace.uiState.value.portalPaymentError?.contains("Only parent") == true)
    }
}

private class RecordingPortalFinanceRepository : FinanceRepository {
    var lastInitiation: FinancePortalPaymentInput? = null
    var confirmCalls = 0
    private var confirmed = false
    private val confirmedAmount: Double
        get() = if (confirmed) (lastInitiation?.amount ?: 0.0) else 0.0

    override suspend fun loadStatement(studentId: String): Result<StudentFinanceStatement> =
        Result.success(portalStatement(studentId, 1000.0 - confirmedAmount))

    override suspend fun initiatePortalDemoPayment(input: FinancePortalPaymentInput): Result<FinancePortalPayment> {
        lastInitiation = input
        return Result.success(
            FinancePortalPayment("payment-1", "OR-DEMO-0001", input.amount, input.method, "PENDING", "DEMO-REF-1")
        )
    }

    override suspend fun confirmPortalDemoPayment(paymentId: String): Result<FinancePortalPayment> {
        confirmCalls++
        confirmed = true
        return Result.success(
            FinancePortalPayment(
                paymentId,
                "OR-DEMO-0001",
                lastInitiation?.amount ?: 0.0,
                lastInitiation?.method ?: "GCASH",
                "CONFIRMED",
                "DEMO-REF-1"
            )
        )
    }

    private fun <T> unused(): Result<T> = Result.failure(UnsupportedOperationException("Not used in this test."))

    override suspend fun loadOverview(day: String?): Result<FinanceOverview> = unused()
    override suspend fun loadCollections(day: String?, orFrom: String?, orTo: String?): Result<FinanceCollectionsReport> = unused()
    override suspend fun loadAging(): Result<FinanceAgingReport> = unused()
    override suspend fun loadFinanceStudents(query: String?): Result<List<FinanceStudentOption>> = unused()
    override suspend fun loadFeeItems(activeOnly: Boolean?): Result<List<FinanceFeeItem>> = unused()
    override suspend fun saveFeeItem(id: String?, input: FinanceFeeItemInput): Result<FinanceFeeItem> = unused()
    override suspend fun loadAcademicYears(): Result<FinanceAcademicYearCatalog> = unused()
    override suspend fun loadFinanceSections(academicYearId: String): Result<List<FinanceSectionOption>> = unused()
    override suspend fun createAssessment(input: FinanceCreateAssessmentInput): Result<FinanceAssessmentCreated> = unused()
    override suspend fun previewBulkAssessment(input: FinanceBulkAssessmentInput): Result<FinanceBulkAssessmentPreview> = unused()
    override suspend fun createBulkAssessment(input: FinanceBulkAssessmentInput): Result<FinanceBulkAssessmentResult> = unused()
    override suspend fun loadAssessments(studentId: String): Result<List<FinanceAssessmentOption>> = unused()
    override suspend fun loadPayments(status: String?): Result<List<FinancePaymentRecord>> = unused()
    override suspend fun recordPayment(input: FinancePaymentInput): Result<FinanceRecordedReceipt> = unused()
    override suspend fun confirmPayment(paymentId: String): Result<Unit> = unused()
    override suspend fun refundPayment(paymentId: String, note: String): Result<Unit> = unused()
    override suspend fun voidPayment(paymentId: String, reason: String): Result<Unit> = unused()
}

private class FakeStudentPortalRepository : StudentPortalRepository {
    override suspend fun loadProfile() = Result.success(
        StudentPortalData("Test", "Student", null, "Main Campus", null, "Grade 7", "JHS", "2026-2027", "student-1")
    )
    override suspend fun loadSchedule() = Result.success(StudentScheduleData(null, null, emptyList()))
    override suspend fun loadGrades() = Result.success(StudentGradesData(emptyList()))
    override suspend fun loadAttendance() = Result.success(StudentAttendanceData("2026-12", 0, 0, 0, 0, 0, null, emptyList()))
    override suspend fun loadFinance() = Result.success(StudentFinanceData(1000.0, 0.0, 1000.0, emptyList(), emptyList()))
}

private class FakeParentPortalRepository : ParentPortalRepository {
    override suspend fun loadChildren() = Result.success(
        listOf(ParentChildSummary("student-1", "Test", "Student", "Child", null, "Grade 7", "JHS", "2026-2027", 1000.0, 0.0, 1000.0, null, null))
    )

    override suspend fun loadChild(childId: String) = Result.success(
        ParentChildDetail(
            profile = StudentPortalData("Test", "Student", null, "Main Campus", null, "Grade 7", "JHS", "2026-2027", childId),
            grades = StudentGradesData(emptyList()),
            attendance = StudentAttendanceData("2026-12", 0, 0, 0, 0, 0, null, emptyList()),
            finance = ParentFinanceData(1000.0, 0.0, 1000.0, emptyList(), emptyList())
        )
    )
}

private fun portalStatement(studentId: String, outstanding: Double) = StudentFinanceStatement(
    studentId = studentId,
    studentName = "Test Student",
    lrn = null,
    items = listOf(
        FinanceStatementItem("item-1", "2026-2027", "Tuition", 1000.0, 1000.0 - outstanding, outstanding, "assessment-1")
    ),
    payments = emptyList(),
    totalAssessed = 1000.0,
    totalPaidConfirmed = 1000.0 - outstanding,
    totalOutstanding = outstanding,
    creditAdvance = 0.0
)
