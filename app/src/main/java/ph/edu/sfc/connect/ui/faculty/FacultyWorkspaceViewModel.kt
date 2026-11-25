package ph.edu.sfc.connect.ui.faculty

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.AcademicLoad
import ph.edu.sfc.connect.domain.repository.AcademicDataRepository

data class FacultyWorkspaceState(
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val assignedLoads: List<AcademicLoad> = emptyList()
)

class FacultyWorkspaceViewModel(
    private val repository: AcademicDataRepository? = null,
    private val role: String
) : ViewModel() {
    private val isFaculty = role == "FACULTY"
    private val _uiState = MutableStateFlow(
        FacultyWorkspaceState(isConfigured = repository != null && isFaculty)
    )
    val uiState: StateFlow<FacultyWorkspaceState> = _uiState.asStateFlow()

    fun refresh() {
        if (!isFaculty) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "This workspace is available only to faculty accounts."
            )
            return
        }
        val repo = repository
        if (repo == null) {
            _uiState.value = _uiState.value.copy(
                isConfigured = false,
                errorMessage = "Your assigned classes will appear after a secure, approved school API connection is configured."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = repo.loads(mine = true)
            _uiState.value = result.fold(
                onSuccess = { loads ->
                    FacultyWorkspaceState(
                        isConfigured = true,
                        assignedLoads = loads
                    )
                },
                onFailure = { error ->
                    FacultyWorkspaceState(
                        isConfigured = true,
                        errorMessage = error.message ?: "Unable to load your assigned classes."
                    )
                }
            )
        }
    }

    fun clear() {
        _uiState.value = FacultyWorkspaceState(isConfigured = repository != null && isFaculty)
    }
}
