package ph.edu.sfc.connect.ui.elections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.ElectionAdminOverview
import ph.edu.sfc.connect.domain.model.ElectionAdminSummary
import ph.edu.sfc.connect.domain.model.ElectionAuditOverview
import ph.edu.sfc.connect.domain.model.ElectionRollOverview
import ph.edu.sfc.connect.domain.repository.ElectionAdminRepository

data class ElectionAdminState(
    val configured: Boolean = false, val loading: Boolean = false, val error: String? = null,
    val elections: List<ElectionAdminSummary> = emptyList(), val selected: ElectionAdminOverview? = null,
    val roll: ElectionRollOverview? = null, val audit: ElectionAuditOverview? = null,
    val liveTurnout: String? = null, val pendingAction: String? = null
)

class ElectionAdminViewModel(private val repository: ElectionAdminRepository? = null) : ViewModel() {
    private val _state = MutableStateFlow(ElectionAdminState(configured = repository != null))
    val state: StateFlow<ElectionAdminState> = _state.asStateFlow()

    fun refresh() {
        val repo = repository ?: run {
            _state.value = _state.value.copy(configured = false,
                error = "Assigned election management work will appear after a secure, approved school API connection is configured.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = repo.list()
            _state.value = _state.value.copy(loading = false, elections = result.getOrNull().orEmpty(),
                error = result.exceptionOrNull()?.message)
        }
    }

    fun open(id: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, selected = null, roll = null, audit = null)
            val result = repo.detail(id)
            _state.value = _state.value.copy(loading = false, selected = result.getOrNull(),
                error = result.exceptionOrNull()?.message)
        }
    }

    fun inspect() {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val roll = repo.roll(id)
            val audit = repo.audit(id)
            _state.value = _state.value.copy(loading = false, roll = roll.getOrNull(), audit = audit.getOrNull(),
                error = roll.exceptionOrNull()?.message ?: audit.exceptionOrNull()?.message)
        }
    }

    fun refreshTurnout() {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        viewModelScope.launch {
            val result = repo.detail(id)
            _state.value = _state.value.copy(selected = result.getOrNull() ?: _state.value.selected,
                error = result.exceptionOrNull()?.message)
        }
    }

    fun runAction(action: String) {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        if (action !in setOf("open", "close", "publish", "cancel")) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, pendingAction = action)
            val result = repo.lifecycle(id, action)
            _state.value = _state.value.copy(loading = false, pendingAction = null,
                selected = result.getOrNull() ?: _state.value.selected,
                error = result.exceptionOrNull()?.message)
            if (result.isSuccess) inspect()
        }
    }

    fun back() { _state.value = _state.value.copy(selected = null, roll = null, audit = null, error = null) }
    fun clear() { _state.value = ElectionAdminState(configured = repository != null) }
}
