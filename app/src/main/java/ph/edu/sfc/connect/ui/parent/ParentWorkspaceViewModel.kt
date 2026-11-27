package ph.edu.sfc.connect.ui.parent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.data.security.EncryptedOfflineStore
import ph.edu.sfc.connect.domain.model.ParentChildDetail
import ph.edu.sfc.connect.domain.model.ParentChildSummary
import ph.edu.sfc.connect.domain.model.StudentFinanceStatement
import ph.edu.sfc.connect.data.repository.ParentPortalFailure
import ph.edu.sfc.connect.domain.repository.FinanceRepository
import ph.edu.sfc.connect.domain.repository.ParentPortalRepository

data class ParentWorkspaceState(
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val children: List<ParentChildSummary> = emptyList(),
    val selectedChild: ParentChildDetail? = null,
    val isCached: Boolean = false,
    val lastSyncedAtMillis: Long? = null,
    val selectedFinanceStatement: StudentFinanceStatement? = null,
    val financeStatementError: String? = null,
    val paymentAmountText: String = "",
    val paymentMethod: String = "GCASH",
    val isPaymentBusy: Boolean = false,
    val paymentNotice: String? = null,
    val paymentError: String? = null
)

private data class ParentCacheSnapshot(
    val children: List<ParentChildSummary>,
    val details: Map<String, ParentChildDetail>
)

class ParentWorkspaceViewModel(
    private val repository: ParentPortalRepository? = null,
    private val role: String,
    private val offlineStore: EncryptedOfflineStore? = null,
    private val cacheNamespace: String? = null,
    private val financeRepository: FinanceRepository? = null
) : ViewModel() {
    private val gson = Gson()
    private val isParent = role == "PARENT"
    private var cachedDetails: Map<String, ParentChildDetail> = emptyMap()
    private val _uiState = MutableStateFlow(
        ParentWorkspaceState(isConfigured = repository != null && isParent)
    )
    val uiState: StateFlow<ParentWorkspaceState> = _uiState.asStateFlow()

    init {
        restoreCachedSnapshot()
    }

    private fun restoreCachedSnapshot() {
        val namespace = cacheNamespace ?: return
        val saved = runCatching { offlineStore?.read(namespace, CACHE_MAX_AGE_MILLIS) }.getOrNull() ?: return
        val snapshot = runCatching { gson.fromJson(saved.json, ParentCacheSnapshot::class.java) }.getOrNull() ?: return
        cachedDetails = snapshot.details.orEmpty()
        _uiState.value = _uiState.value.copy(
            children = snapshot.children.orEmpty(),
            isCached = true,
            lastSyncedAtMillis = saved.savedAtMillis
        )
    }

    private fun persistSnapshot(children: List<ParentChildSummary>, details: Map<String, ParentChildDetail>) {
        runCatching {
            val namespace = cacheNamespace ?: return@runCatching
            offlineStore?.write(namespace, gson.toJson(ParentCacheSnapshot(children, details)))
        }
    }

    fun refresh() {
        if (!isParent) {
            _uiState.value = _uiState.value.copy(errorMessage = "This family workspace is available only to parent accounts.")
            return
        }
        val repo = repository
        if (repo == null) {
            val current = _uiState.value
            val hasData = current.children.isNotEmpty()
            _uiState.value = current.copy(
                isConfigured = false,
                isLoading = false,
                isCached = hasData,
                errorMessage = if (hasData) {
                    "Offline mode: showing linked learners saved on this device. Reconnect to refresh their records."
                } else {
                    "Your linked-child records will appear after a secure, approved school API connection is configured and you sync them."
                }
            )
            return
        }
        viewModelScope.launch {
            val previous = _uiState.value
            _uiState.value = previous.copy(
                isLoading = true,
                errorMessage = null,
                selectedChild = null,
                selectedFinanceStatement = null,
                financeStatementError = null,
                paymentAmountText = "",
                paymentNotice = null,
                paymentError = null
            )
            val result = repo.loadChildren()
            _uiState.value = result.fold(
                onSuccess = { children ->
                    cachedDetails = cachedDetails.filterKeys { id -> children.any { it.id == id } }
                    persistSnapshot(children, cachedDetails)
                    ParentWorkspaceState(
                        isConfigured = true,
                        children = children,
                        isCached = false,
                        lastSyncedAtMillis = System.currentTimeMillis()
                    )
                },
                onFailure = { error ->
                    val hasData = previous.children.isNotEmpty()
                    previous.copy(
                        isConfigured = true,
                        isLoading = false,
                        isCached = hasData,
                        errorMessage = if (hasData) {
                            "Unable to refresh. Showing previously saved linked-child records. " +
                                (error.message ?: "")
                        } else {
                            error.message ?: "Unable to load linked-child records."
                        }
                    )
                }
            )
        }
    }

    fun openChild(childId: String) {
        if (!isParent || childId.isBlank() || _uiState.value.isPaymentBusy) return
        val repo = repository
        if (repo == null) {
            val cached = cachedDetails[childId]
            _uiState.value = _uiState.value.copy(
                selectedChild = cached,
                selectedFinanceStatement = null,
                financeStatementError = null,
                paymentAmountText = "",
                paymentNotice = null,
                paymentError = null,
                isLoading = false,
                errorMessage = if (cached == null) {
                    "These child details have not been saved on this device. Reconnect to load them."
                } else {
                    "Offline mode: showing saved child details. School records are read-only."
                }
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                selectedChild = null,
                selectedFinanceStatement = null,
                financeStatementError = null,
                paymentAmountText = "",
                paymentNotice = null,
                paymentError = null
            )

            // childId comes from the authenticated parent's linked-child list. The I-LEARN
            // API independently verifies the guardian relationship for every statement read.
            val childResult = repo.loadChild(childId)
            val detail = childResult.getOrNull()
            if (detail == null) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    selectedChild = null,
                    errorMessage = childResult.exceptionOrNull()?.message ?: "Unable to load this linked learner."
                )
                return@launch
            }

            // A detailed finance statement is an enhancement to the parent portal detail.
            // If that endpoint is unavailable, keep the existing parent-authorized summary
            // and payment history visible rather than hiding the entire child workspace.
            val statementResult = financeRepository?.loadStatement(childId)
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                selectedChild = detail,
                selectedFinanceStatement = statementResult?.getOrNull(),
                financeStatementError = when {
                    financeRepository == null -> "Detailed statement service is not configured. Showing the linked-child finance summary."
                    statementResult?.isFailure == true -> statementResult.exceptionOrNull()?.message
                        ?: "Detailed statement is temporarily unavailable. Showing the linked-child finance summary."
                    else -> null
                }
            )

            cachedDetails = cachedDetails + (childId to detail)
            persistSnapshot(_uiState.value.children, cachedDetails)
            _uiState.value = _uiState.value.copy(
                isCached = false,
                lastSyncedAtMillis = System.currentTimeMillis()
            )
        }
    }

    fun updatePaymentAmount(value: String) {
        _uiState.value = _uiState.value.copy(paymentAmountText = value.take(16), paymentError = null)
    }

    fun selectPaymentMethod(method: String) {
        if (method in setOf("GCASH", "MAYA")) {
            _uiState.value = _uiState.value.copy(paymentMethod = method, paymentError = null)
        }
    }

    fun initiatePayment(assessmentId: String) {
        val current = _uiState.value
        if (!isParent || current.isPaymentBusy) return
        if (current.isCached) {
            _uiState.value = current.copy(paymentError = "Reconnect and refresh the child record before starting a payment.")
            return
        }
        val child = current.selectedChild
        val assessment = child?.finance?.assessments?.firstOrNull { it.id == assessmentId }
        val validation = validateParentPaymentInput(assessment, current.paymentAmountText, current.paymentMethod)
        if (validation != null) {
            _uiState.value = current.copy(paymentError = validation, paymentNotice = null)
            return
        }
        val repo = repository
        if (repo == null) {
            _uiState.value = current.copy(paymentError = "The family payment service is not configured.")
            return
        }
        val childId = child?.profile?.studentId?.takeIf(String::isNotBlank)
        if (childId == null) {
            _uiState.value = current.copy(paymentError = "The linked learner identity is unavailable. Refresh the child record.")
            return
        }
        val amount = current.paymentAmountText.trim().toDouble()
        viewModelScope.launch {
            _uiState.value = current.copy(isPaymentBusy = true, paymentError = null, paymentNotice = null)
            val result = repo.initiatePayment(assessmentId, amount, current.paymentMethod)
            val payment = result.getOrNull()
            if (payment == null) {
                val error = result.exceptionOrNull()
                val message = if (error is ParentPortalFailure.NetworkUnavailable) {
                    "Connection lost. The request may have reached the school service; refresh payment history before trying again."
                } else {
                    error?.message ?: "Unable to start the demo payment."
                }
                _uiState.value = _uiState.value.copy(isPaymentBusy = false, paymentError = message)
                return@launch
            }
            val latest = _uiState.value
            val selected = latest.selectedChild
            val updated = if (selected?.profile?.studentId == childId) {
                selected.copy(finance = selected.finance.copy(
                    payments = selected.finance.payments.filterNot { it.id == payment.id } + payment
                ))
            } else selected
            if (updated != null && updated.profile.studentId == childId) {
                cachedDetails = cachedDetails + (childId to updated)
                persistSnapshot(latest.children, cachedDetails)
            }
            _uiState.value = latest.copy(
                isPaymentBusy = false,
                selectedChild = updated,
                paymentAmountText = "",
                paymentNotice = "Demo payment ${payment.orNumber} is PENDING. No money has moved. Confirm it below only in the QA demo.",
                paymentError = null
            )
        }
    }

    fun confirmPayment(paymentId: String) {
        val current = _uiState.value
        if (!isParent || current.isPaymentBusy || current.isCached) return
        val child = current.selectedChild
        val pending = child?.finance?.payments?.firstOrNull {
            it.id == paymentId && it.status == "PENDING" && it.reference?.startsWith("MOCK-") == true
        }
        if (pending == null || paymentId.isBlank()) {
            _uiState.value = current.copy(paymentError = "Only a pending QA demo payment for this linked learner can be confirmed.")
            return
        }
        val repo = repository
        if (repo == null) {
            _uiState.value = current.copy(paymentError = "The family payment service is not configured.")
            return
        }
        val childId = child.profile.studentId?.takeIf(String::isNotBlank)
        if (childId == null) {
            _uiState.value = current.copy(paymentError = "The linked learner identity is unavailable. Refresh the child record.")
            return
        }
        viewModelScope.launch {
            _uiState.value = current.copy(isPaymentBusy = true, paymentError = null, paymentNotice = null)
            val result = repo.confirmPayment(paymentId)
            val confirmed = result.getOrNull()
            if (confirmed == null) {
                val error = result.exceptionOrNull()
                val message = if (error is ParentPortalFailure.NetworkUnavailable) {
                    "Connection lost while confirming. Refresh payment history before trying again; the request may already have reached the server."
                } else {
                    error?.message ?: "Unable to confirm the demo payment."
                }
                _uiState.value = _uiState.value.copy(isPaymentBusy = false, paymentError = message)
                return@launch
            }

            val latest = _uiState.value
            val latestChild = latest.selectedChild
            val fallback = latestChild?.takeIf { it.profile.studentId == childId }?.let { currentChild ->
                currentChild.copy(
                    finance = currentChild.finance.copy(
                        payments = currentChild.finance.payments.map { if (it.id == paymentId) confirmed else it }
                    )
                )
            }
            val childRefresh = repo.loadChild(childId)
            val statementRefresh = financeRepository?.loadStatement(childId)
            val refreshed = childRefresh.getOrNull() ?: fallback
            if (refreshed != null) {
                cachedDetails = cachedDetails + (childId to refreshed)
                persistSnapshot(latest.children, cachedDetails)
            }
            val notice = buildString {
                append("Demo payment ${confirmed.orNumber} is CONFIRMED in the QA database only. No real money moved.")
                if (childRefresh.isFailure) append(" Refresh the child record before starting another payment.")
            }
            _uiState.value = latest.copy(
                isLoading = false,
                isPaymentBusy = false,
                selectedChild = refreshed,
                selectedFinanceStatement = statementRefresh?.getOrNull() ?: latest.selectedFinanceStatement,
                financeStatementError = when {
                    financeRepository == null -> "Detailed statement service is not configured. Showing the linked-child finance summary."
                    statementRefresh?.isFailure == true -> statementRefresh.exceptionOrNull()?.message
                        ?: "Detailed statement is temporarily unavailable. Showing the linked-child finance summary."
                    else -> null
                },
                isCached = false,
                lastSyncedAtMillis = if (childRefresh.isSuccess) System.currentTimeMillis() else latest.lastSyncedAtMillis,
                paymentNotice = notice,
                paymentError = null
            )
        }
    }

    fun backToChildren() {
        if (_uiState.value.isPaymentBusy) return
        _uiState.value = _uiState.value.copy(
            selectedChild = null,
            selectedFinanceStatement = null,
            financeStatementError = null,
            errorMessage = null,
            paymentAmountText = "",
            paymentNotice = null,
            paymentError = null
        )
    }

    fun clear() {
        cachedDetails = emptyMap()
        _uiState.value = ParentWorkspaceState(isConfigured = repository != null && isParent)
    }

    private companion object {
        const val CACHE_MAX_AGE_MILLIS = 24L * 60L * 60L * 1000L
    }
}
