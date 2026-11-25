package ph.edu.sfc.connect.ui.academic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.data.repository.canReadAcademicCatalogueRole
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.AcademicDataRepository

data class AcademicUiState(
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val years: List<AcademicYear> = emptyList(),
    val sections: List<AcademicSection> = emptyList(),
    val subjects: List<AcademicSubject> = emptyList(),
    val faculty: List<AcademicFacultyMember> = emptyList(),
    val loads: List<AcademicLoad> = emptyList()
)

class AcademicViewModel(
    private val repository: AcademicDataRepository? = null,
    role: String
) : ViewModel() {
    private val allowed = canReadAcademicCatalogueRole(role)
    private val _uiState = MutableStateFlow(AcademicUiState(isConfigured = repository != null && allowed))
    val uiState: StateFlow<AcademicUiState> = _uiState.asStateFlow()

    fun refresh() {
        val repo = repository
        if (!allowed) {
            _uiState.value = _uiState.value.copy(errorMessage = "Your account is not permitted to view the academic catalogue.")
            return
        }
        if (repo == null) {
            _uiState.value = _uiState.value.copy(
                isConfigured = false,
                errorMessage = "Academic services will be available after a secure, approved school API connection is configured."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val years = repo.academicYears()
            val sections = repo.sections()
            val subjects = repo.subjects()
            val faculty = repo.faculty()
            val loads = repo.loads()
            val failures = listOf(years, sections, subjects, faculty, loads).mapNotNull { it.exceptionOrNull() }
            _uiState.value = AcademicUiState(
                isConfigured = true,
                isLoading = false,
                errorMessage = failures.firstOrNull()?.message,
                years = years.getOrDefault(emptyList()),
                sections = sections.getOrDefault(emptyList()),
                subjects = subjects.getOrDefault(emptyList()),
                faculty = faculty.getOrDefault(emptyList()),
                loads = loads.getOrDefault(emptyList())
            )
        }
    }

    fun clear() {
        _uiState.value = AcademicUiState(isConfigured = repository != null && allowed)
    }
}
