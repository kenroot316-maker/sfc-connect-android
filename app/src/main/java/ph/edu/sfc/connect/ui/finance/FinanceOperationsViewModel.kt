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
    val fees: List<FinanceFeeItem> = emptyList(),
    val students: List<FinanceStudentOption> = emptyList(),
    val assessments: List<FinanceAssessmentOption> = emptyList(),
    val payments: List<FinancePaymentRecord> = emptyList(),
    val paymentStatus: String = "ALL",
    val error: String? = null,
    val message: String? = null
)

class FinanceOperationsViewModel(private val repository: FinanceRepository?) : ViewModel() {
    private val _state = MutableStateFlow(FinanceOperationsUiState())
    val state: StateFlow<FinanceOperationsUiState> = _state.asStateFlow()

    fun refresh() {
        val source = repository
        if (source == null) {
            _state.value = _state.value.copy(loading = false, error = "Finance service is not available in this session.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, loadingStudents = true, error = null)
            val students = source.loadFinanceStudents()
            val fees = source.loadFeeItems()
            val payments = source.loadPayments(_state.value.paymentStatus)
            val errors = listOf(students.exceptionOrNull(), fees.exceptionOrNull(), payments.exceptionOrNull()).filterNotNull()
            _state.value = _state.value.copy(
                loading = false,
                loadingStudents = false,
                students = students.getOrElse { _state.value.students },
                fees = fees.getOrElse { _state.value.fees },
                payments = payments.getOrElse { _state.value.payments },
                error = errors.firstOrNull()?.message
            )
        }
    }

    fun selectPaymentStatus(status: String) {
        _state.value = _state.value.copy(paymentStatus = status, error = null)
        reloadPayments()
    }

    fun searchStudents(query: String) {
        val source = repository ?: return
        val term = query.trim().take(100).takeIf(String::isNotEmpty)
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingStudents = true, error = null)
            val result = source.loadFinanceStudents(term)
            _state.value = _state.value.copy(
                loadingStudents = false,
                students = result.getOrElse { emptyList() },
                error = result.exceptionOrNull()?.message
            )
        }
    }

    fun loadAssessments(studentId: String) {
        val source = repository ?: return
        if (studentId.isBlank()) {
            _state.value = _state.value.copy(assessments = emptyList(), loadingAssessments = false)
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(assessments = emptyList(), loadingAssessments = true, error = null)
            val result = source.loadAssessments(studentId)
            _state.value = _state.value.copy(loadingAssessments = false, assessments = result.getOrElse { emptyList() }, error = result.exceptionOrNull()?.message)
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
        val refreshed = source.loadPayments(_state.value.paymentStatus)
        _state.value = _state.value.copy(
            saving = false,
            payments = refreshed.getOrElse { _state.value.payments },
            error = refreshed.exceptionOrNull()?.message,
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
        val refreshed = source.loadPayments(_state.value.paymentStatus)
        _state.value = _state.value.copy(
            saving = false,
            payments = refreshed.getOrElse { _state.value.payments },
            error = refreshed.exceptionOrNull()?.message,
            message = "Payment record updated."
        )
        return true
    }

    private fun reloadPayments() {
        val source = repository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = source.loadPayments(_state.value.paymentStatus)
            _state.value = _state.value.copy(loading = false, payments = result.getOrElse { _state.value.payments }, error = result.exceptionOrNull()?.message)
        }
    }

    private fun fail(message: String): Boolean {
        _state.value = _state.value.copy(saving = false, error = message)
        return false
    }
}
