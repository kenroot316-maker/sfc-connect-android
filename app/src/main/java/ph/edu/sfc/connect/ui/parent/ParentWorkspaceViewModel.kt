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
import ph.edu.sfc.connect.domain.model.FinancePortalPayment
import ph.edu.sfc.connect.domain.model.FinancePortalPaymentInput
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
    val portalPayment: FinancePortalPayment? = null,
    val isPortalPaymentBusy: Boolean = false,
    val portalPaymentError: String? = null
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
                portalPayment = null,
                portalPaymentError = null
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
        if (!isParent || childId.isBlank()) return
        val repo = repository
        if (repo == null) {
            val cached = cachedDetails[childId]
            _uiState.value = _uiState.value.copy(
                selectedChild = cached,
                selectedFinanceStatement = null,
                financeStatementError = null,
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
                portalPayment = null,
                portalPaymentError = null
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

    fun startPortalDemoPayment(assessmentId: String, amount: Double, method: String) {
        if (!isParent) {
            _uiState.value = _uiState.value.copy(portalPaymentError = "Only parent accounts can use linked-child payments.")
            return
        }
        val current = _uiState.value
        val statement = current.selectedFinanceStatement
        val allowedBalance = statement?.items?.filter { it.assessmentId == assessmentId }?.sumOf { it.outstanding } ?: 0.0
        val normalizedMethod = method.trim().uppercase()
        val repo = financeRepository
        if (repo == null) {
            _uiState.value = current.copy(portalPaymentError = "The demo payment service is unavailable while offline.")
            return
        }
        if (statement == null || assessmentId.isBlank() || allowedBalance <= 0.005 ||
            !amount.isFinite() || amount <= 0.0 || amount > allowedBalance + 0.005 ||
            normalizedMethod !in setOf("GCASH", "MAYA")) {
            _uiState.value = current.copy(portalPaymentError = "The selected linked-child fee or amount is no longer valid. Refresh the statement and try again.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isPortalPaymentBusy = true, portalPayment = null, portalPaymentError = null)
            val result = repo.initiatePortalDemoPayment(FinancePortalPaymentInput(assessmentId, amount, normalizedMethod))
            _uiState.value = _uiState.value.copy(
                isPortalPaymentBusy = false,
                portalPayment = result.getOrNull(),
                portalPaymentError = result.exceptionOrNull()?.message
            )
        }
    }

    fun confirmPortalDemoPayment() {
        if (!isParent) return
        val repo = financeRepository ?: return
        val current = _uiState.value
        val pending = current.portalPayment ?: return
        if (pending.status != "PENDING") return
        val studentId = current.selectedFinanceStatement?.studentId ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isPortalPaymentBusy = true, portalPaymentError = null)
            val result = repo.confirmPortalDemoPayment(pending.id)
            if (result.isFailure) {
                _uiState.value = _uiState.value.copy(
                    isPortalPaymentBusy = false,
                    portalPaymentError = result.exceptionOrNull()?.message ?: "The demo payment could not be confirmed."
                )
                return@launch
            }
            val confirmed = result.getOrThrow()
            val refreshedStatement = repo.loadStatement(studentId)
            val refreshedChild = repository?.loadChild(studentId)?.getOrNull()
            _uiState.value = _uiState.value.copy(
                isPortalPaymentBusy = false,
                portalPayment = confirmed,
                portalPaymentError = null,
                selectedFinanceStatement = refreshedStatement.getOrNull() ?: _uiState.value.selectedFinanceStatement,
                selectedChild = refreshedChild ?: _uiState.value.selectedChild,
                financeStatementError = if (refreshedStatement.isFailure) {
                    "Demo payment confirmed. The updated child statement could not be refreshed yet."
                } else null
            )
        }
    }

    fun clearPortalDemoPayment() {
        if (_uiState.value.isPortalPaymentBusy) return
        _uiState.value = _uiState.value.copy(portalPayment = null, portalPaymentError = null)
    }

    fun backToChildren() {
        _uiState.value = _uiState.value.copy(
            selectedChild = null,
            selectedFinanceStatement = null,
            financeStatementError = null,
            portalPayment = null,
            portalPaymentError = null,
            errorMessage = null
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
