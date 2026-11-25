package ph.edu.sfc.connect.ui.parent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.ParentChildDetail
import ph.edu.sfc.connect.domain.model.ParentChildSummary
import ph.edu.sfc.connect.domain.repository.ParentPortalRepository

data class ParentWorkspaceState(
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val children: List<ParentChildSummary> = emptyList(),
    val selectedChild: ParentChildDetail? = null
)

class ParentWorkspaceViewModel(
    private val repository: ParentPortalRepository? = null,
    private val role: String
) : ViewModel() {
    private val isParent = role == "PARENT"
    private val _uiState = MutableStateFlow(ParentWorkspaceState(isConfigured = repository != null && isParent))
    val uiState: StateFlow<ParentWorkspaceState> = _uiState.asStateFlow()

    fun refresh() {
        if (!isParent) {
            _uiState.value = _uiState.value.copy(errorMessage = "This family workspace is available only to parent accounts.")
            return
        }
        val repo = repository
        if (repo == null) {
            _uiState.value = _uiState.value.copy(isConfigured = false,
                errorMessage = "Linked-child information will appear after a secure, approved school API connection is configured.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, selectedChild = null)
            val result = repo.loadChildren()
            _uiState.value = if (result.isSuccess) ParentWorkspaceState(
                isConfigured = true, children = result.getOrNull().orEmpty()
            ) else ParentWorkspaceState(isConfigured = true, errorMessage = result.exceptionOrNull()?.message)
        }
    }

    fun openChild(childId: String) {
        if (!isParent) return
        val repo = repository ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, selectedChild = null)
            val result = repo.loadChild(childId)
            _uiState.value = _uiState.value.copy(isLoading = false,
                selectedChild = result.getOrNull(), errorMessage = result.exceptionOrNull()?.message)
        }
    }

    fun backToChildren() {
        _uiState.value = _uiState.value.copy(selectedChild = null, errorMessage = null)
    }

    fun clear() {
        _uiState.value = ParentWorkspaceState(isConfigured = repository != null && isParent)
    }
}
