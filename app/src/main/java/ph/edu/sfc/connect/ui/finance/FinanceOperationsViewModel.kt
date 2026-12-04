package ph.edu.sfc.connect.ui.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.FinanceRepository

data class FinanceOperationsUiState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val loadingAssessments: Boolean = false,
    val loadingStudents: Boolean = false,
    val loadingSections: Boolean = false,
    val loadingBulkPreview: Boolean = false,
    val loadingStatement: Boolean = false,
    val statement: StudentFinanceStatement? = null,
    val academicYears: List<FinanceAcademicYear> = emptyList(),
    val activeAcademicYearId: String? = null,
    val sections: List<FinanceSectionOption> = emptyList(),
    val bulkPreview: FinanceBulkAssessmentPreview? = null,
    val bulkPreviewFor: FinanceBulkAssessmentInput? = null,
    val fees: List<FinanceFeeItem> = emptyList(),
    val students: List<FinanceStudentOption> = emptyList(),
    val assessments: List<FinanceAssessmentOption> = emptyList(),
    val assessmentsStudentId: String? = null,
    val payments: List<FinancePaymentRecord> = emptyList(),
    val paymentStatus: String = "ALL",
    val error: String? = null,
    val message: String? = null
)

class FinanceOperationsViewModel(private val repository: FinanceRepository?) : ViewModel() {
    private val _state = MutableStateFlow(FinanceOperationsUiState())
    val state: StateFlow<FinanceOperationsUiState> = _state.asStateFlow()

    // Only the newest lookup for a screen selection may publish its result.
    // This prevents slow responses for a previous student/filter from replacing
    // data for the selection that is currently visible.
    private var studentsRequestGeneration = 0L
    private var sectionsRequestGeneration = 0L
    private var statementRequestGeneration = 0L
    private var assessmentsRequestGeneration = 0L
    private var paymentsRequestGeneration = 0L

    fun refresh() {
        val source = repository
        if (source == null) {
            _state.value = _state.value.copy(loading = false, error = "Finance service is not available in this session.")
            return
        }
        val studentsRequest = ++studentsRequestGeneration
        val paymentsRequest = ++paymentsRequestGeneration
        val sectionsRequest = ++sectionsRequestGeneration
        val requestedPaymentStatus = _state.value.paymentStatus
        _state.value = _state.value.copy(
            loading = true,
            loadingStudents = true,
            loadingSections = true,
            error = null
        )
        viewModelScope.launch {
            val students = source.loadFinanceStudents()
            val fees = source.loadFeeItems()
            val payments = source.loadPayments(requestedPaymentStatus)
            val years = source.loadAcademicYears()
            val catalog = years.getOrNull()
            val chosenYearId = catalog?.activeYearId?.takeIf(String::isNotBlank) ?: catalog?.years?.firstOrNull()?.id
            val sections = if (!chosenYearId.isNullOrBlank()) source.loadFinanceSections(chosenYearId) else Result.success(emptyList())

            val studentsStillCurrent = studentsRequest == studentsRequestGeneration
            val paymentsStillCurrent = paymentsRequest == paymentsRequestGeneration
            val sectionsStillCurrent = sectionsRequest == sectionsRequestGeneration
            val current = _state.value
            val errors = listOf(
                if (studentsStillCurrent) students.exceptionOrNull() else null,
                fees.exceptionOrNull(),
                if (paymentsStillCurrent) payments.exceptionOrNull() else null,
                years.exceptionOrNull(),
                if (sectionsStillCurrent) sections.exceptionOrNull() else null
            ).filterNotNull()
            _state.value = current.copy(
                loading = false,
                loadingStudents = if (studentsStillCurrent) false else current.loadingStudents,
                loadingSections = if (sectionsStillCurrent) false else current.loadingSections,
                students = if (studentsStillCurrent) students.getOrElse { current.students } else current.students,
                fees = fees.getOrElse { current.fees },
                payments = if (paymentsStillCurrent) payments.getOrElse { current.payments } else current.payments,
                academicYears = catalog?.years ?: current.academicYears,
                activeAcademicYearId = chosenYearId ?: current.activeAcademicYearId,
                sections = if (sectionsStillCurrent) sections.getOrElse { current.sections } else current.sections,
                error = errors.firstOrNull()?.message
            )
        }
    }

    fun loadFinanceSections(academicYearId: String) {
        val request = ++sectionsRequestGeneration
        val source = repository ?: return
        if (academicYearId.isBlank()) {
            _state.value = _state.value.copy(sections = emptyList(), loadingSections = false)
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingSections = true, error = null)
            val result = source.loadFinanceSections(academicYearId)
            if (request != sectionsRequestGeneration) return@launch
            _state.value = _state.value.copy(
                loadingSections = false,
                sections = result.getOrElse { emptyList() },
                error = result.exceptionOrNull()?.message
            )
        }
    }

    suspend fun createAssessment(input: FinanceCreateAssessmentInput): Boolean {
        val source = repository ?: return fail("Finance service is not available in this session.")
        if (input.studentId.isBlank() || input.academicYearId.isBlank() || input.feeItemIds.isEmpty()) {
            return fail("Select a student, academic year and at least one active fee item.")
        }
        val latestStartingYearId = _state.value.academicYears.firstOrNull()?.id
        if (!isSingleAssessmentYearSupported(input.academicYearId, latestStartingYearId)) {
            return fail("The current API creates single-student assessments for the latest-starting academic year only. Historical-year selection is locked until explicit-year support is deployed.")
        }
        _state.value = _state.value.copy(saving = true, error = null, message = null)
        val result = source.createAssessment(input)
        if (result.isFailure) {
            _state.value = _state.value.copy(saving = false, error = result.exceptionOrNull()?.message ?: "The assessment was not created.")
            return false
        }
        val created = result.getOrThrow()
        _state.value = _state.value.copy(
            saving = false,
            message = "Assessment created for ${input.academicYearCode}: ${created.itemCount} fee items, ${java.text.NumberFormat.getCurrencyInstance(java.util.Locale("en", "PH")).format(created.total)} total.",
            bulkPreview = null,
            bulkPreviewFor = null
        )
        return true
    }

    suspend fun previewBulkAssessment(input: FinanceBulkAssessmentInput): FinanceBulkAssessmentPreview? {
        val source = repository ?: run { fail("Finance service is not available in this session."); return null }
        if (!input.isValidBulkInput()) {
            fail("Choose a scope, academic year, active fee items and the matching section or grade level.")
            return null
        }
        _state.value = _state.value.copy(loadingBulkPreview = true, error = null, message = null, bulkPreview = null, bulkPreviewFor = null)
        val result = source.previewBulkAssessment(input)
        if (result.isFailure) {
            _state.value = _state.value.copy(loadingBulkPreview = false, error = result.exceptionOrNull()?.message ?: "The bulk preview could not be loaded.")
            return null
        }
        val preview = result.getOrThrow()
        _state.value = _state.value.copy(loadingBulkPreview = false, bulkPreview = preview, bulkPreviewFor = input)
        return preview
    }

    suspend fun createBulkAssessment(input: FinanceBulkAssessmentInput): Boolean {
        val source = repository ?: return fail("Finance service is not available in this session.")
        val preview = _state.value.bulkPreview
        if (_state.value.bulkPreviewFor != input || preview == null) return fail("Run a fresh preview before creating bulk assessments.")
        if (!isFinanceBulkTargetCountAllowed(preview.targets)) return fail("Bulk assessment requires 1–500 eligible students. Split this scope into smaller runs.")
        _state.value = _state.value.copy(saving = true, error = null, message = null)
        val result = source.createBulkAssessment(input)
        if (result.isFailure) {
            _state.value = _state.value.copy(saving = false, error = result.exceptionOrNull()?.message ?: "The bulk assessment was not completed.")
            return false
        }
        val outcome = result.getOrThrow()
        _state.value = _state.value.copy(
            saving = false,
            bulkPreview = null,
            bulkPreviewFor = null,
            message = "Bulk assessment complete: ${outcome.created} created, ${outcome.skipped} existing assessments skipped."
        )
        return true
    }

    fun clearBulkAssessmentPreview() {
        _state.value = _state.value.copy(bulkPreview = null, bulkPreviewFor = null, error = null)
    }

    private fun FinanceBulkAssessmentInput.isValidBulkInput(): Boolean =
        academicYearId.isNotBlank() && feeItemIds.isNotEmpty() && feeItemIds.none(String::isBlank) &&
            feeItemIds.distinct().size == feeItemIds.size &&
            when (scope) {
                "SECTION" -> !sectionId.isNullOrBlank() && gradeLevel.isNullOrBlank()
                "GRADE_LEVEL" -> !gradeLevel.isNullOrBlank() && sectionId.isNullOrBlank()
                else -> false
            }

    fun selectPaymentStatus(status: String) {
        _state.value = _state.value.copy(paymentStatus = status, error = null)
        reloadPayments()
    }

    fun searchStudents(query: String) {
        val request = ++studentsRequestGeneration
        val source = repository ?: return
        val term = query.trim().take(100).takeIf(String::isNotEmpty)
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingStudents = true, error = null)
            val result = source.loadFinanceStudents(term)
            if (request != studentsRequestGeneration) return@launch
            _state.value = _state.value.copy(
                loadingStudents = false,
                students = result.getOrElse { emptyList() },
                error = result.exceptionOrNull()?.message
            )
        }
    }

    fun loadStudentStatement(studentId: String) {
        val request = ++statementRequestGeneration
        val source = repository
        if (source == null) {
            _state.value = _state.value.copy(loadingStatement = false, statement = null, error = "Finance service is not available in this session.")
            return
        }
        if (studentId.isBlank()) {
            _state.value = _state.value.copy(loadingStatement = false, statement = null, error = "Select a student to view the account statement.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingStatement = true, statement = null, error = null)
            val result = source.loadStatement(studentId)
            if (request != statementRequestGeneration) return@launch
            _state.value = _state.value.copy(
                loadingStatement = false,
                statement = result.getOrNull(),
                error = result.exceptionOrNull()?.message
            )
        }
    }

    fun clearStudentStatement() {
        statementRequestGeneration++
        _state.value = _state.value.copy(loadingStatement = false, statement = null, error = null)
    }

    fun loadAssessments(studentId: String) {
        val request = ++assessmentsRequestGeneration
        val source = repository ?: run {
            _state.value = _state.value.copy(
                assessments = emptyList(), assessmentsStudentId = null, loadingAssessments = false,
                error = "Finance service is not available in this session."
            )
            return
        }
        if (studentId.isBlank()) {
            _state.value = _state.value.copy(assessments = emptyList(), assessmentsStudentId = null, loadingAssessments = false)
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(
                assessments = emptyList(), assessmentsStudentId = null, loadingAssessments = true, error = null
            )
            val result = source.loadAssessments(studentId)
            if (request != assessmentsRequestGeneration) return@launch
            _state.value = _state.value.copy(
                loadingAssessments = false,
                assessments = result.getOrElse { emptyList() },
                assessmentsStudentId = studentId.takeIf { result.isSuccess },
                error = result.exceptionOrNull()?.message
            )
        }
    }

    suspend fun saveFeeItem(id: String?, input: FinanceFeeItemInput): Boolean {
        val source = repository ?: return fail("Finance service is not available in this session.")
        if (input.name.isBlank() || !input.amount.isFinite() || input.amount < 0.0 || input.amount > 10_000_000.0) {
            return fail("Enter a fee name and a valid non-negative amount.")
        }
        _state.value = _state.value.copy(saving = true, error = null, message = null)
        val result = source.saveFeeItem(id, input)
        if (result.isFailure) {
            _state.value = _state.value.copy(saving = false, error = result.exceptionOrNull()?.message ?: "The fee item was not saved.")
            return false
        }
        val refreshed = source.loadFeeItems()
        _state.value = _state.value.copy(
            saving = false,
            fees = refreshed.getOrElse { _state.value.fees },
            error = refreshed.exceptionOrNull()?.message,
            message = if (id.isNullOrBlank()) "Fee item created." else "Fee item updated."
        )
        return true
    }

    suspend fun recordPayment(input: FinancePaymentInput): FinanceRecordedReceipt? {
        val source = repository ?: run { fail("Finance service is not available in this session."); return null }
        if (input.studentId.isBlank() || !input.amount.isFinite() || input.amount <= 0.0) {
            fail("Select a student and enter an amount greater than zero.")
            return null
        }
        _state.value = _state.value.copy(saving = true, error = null, message = null)
        val result = source.recordPayment(input)
        if (result.isFailure) {
            _state.value = _state.value.copy(saving = false, error = result.exceptionOrNull()?.message ?: "The payment was not recorded.")
            return null
        }
        val receipt = result.getOrThrow()
        val refreshError = refreshPaymentsAfterMutation(source)
        _state.value = _state.value.copy(
            saving = false,
            error = refreshError,
            message = "Payment recorded and official receipt ${receipt.orNumber} issued."
        )
        return receipt
    }

    suspend fun confirmPayment(paymentId: String): Boolean = performPaymentAction { it.confirmPayment(paymentId) }

    suspend fun refundPayment(paymentId: String, note: String): Boolean {
        if (note.isBlank()) return fail("Enter the refund note.")
        return performPaymentAction { it.refundPayment(paymentId, note) }
    }

    suspend fun voidPayment(paymentId: String, reason: String): Boolean {
        if (reason.isBlank()) return fail("Enter the void reason.")
        return performPaymentAction { it.voidPayment(paymentId, reason) }
    }

    fun clearFeedback() {
        _state.value = _state.value.copy(error = null, message = null)
    }

    private suspend fun performPaymentAction(action: suspend (FinanceRepository) -> Result<Unit>): Boolean {
        val source = repository ?: return fail("Finance service is not available in this session.")
        _state.value = _state.value.copy(saving = true, error = null, message = null)
        val result = action(source)
        if (result.isFailure) {
            _state.value = _state.value.copy(saving = false, error = result.exceptionOrNull()?.message ?: "The payment action was not completed.")
            return false
        }
        val refreshError = refreshPaymentsAfterMutation(source)
        _state.value = _state.value.copy(
            saving = false,
            error = refreshError,
            message = "Payment record updated."
        )
        return true
    }

    private suspend fun refreshPaymentsAfterMutation(source: FinanceRepository): String? {
        val request = ++paymentsRequestGeneration
        val status = _state.value.paymentStatus
        val result = source.loadPayments(status)
        if (request != paymentsRequestGeneration) return null
        _state.value = _state.value.copy(payments = result.getOrElse { _state.value.payments })
        return result.exceptionOrNull()?.message
    }

    private fun reloadPayments() {
        val source = repository ?: return
        val request = ++paymentsRequestGeneration
        val status = _state.value.paymentStatus
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = source.loadPayments(status)
            if (request != paymentsRequestGeneration) return@launch
            _state.value = _state.value.copy(
                loading = false,
                payments = result.getOrElse { _state.value.payments },
                error = result.exceptionOrNull()?.message
            )
        }
    }

    private fun fail(message: String): Boolean {
        _state.value = _state.value.copy(saving = false, error = message)
        return false
    }
}
