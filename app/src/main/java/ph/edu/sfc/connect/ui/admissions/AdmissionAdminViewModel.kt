package ph.edu.sfc.connect.ui.admissions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.AdmissionApplicationDetail
import ph.edu.sfc.connect.domain.model.AdmissionApplicationSummary
import ph.edu.sfc.connect.domain.model.AdmissionWindowAdmin
import ph.edu.sfc.connect.domain.repository.AdmissionAdminRepository
import ph.edu.sfc.connect.data.repository.canReadAdmissionsRole

data class AdmissionAdminUiState(
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val isDetailLoading: Boolean = false,
    val errorMessage: String? = null,
    val windows: List<AdmissionWindowAdmin> = emptyList(),
    val applications: List<AdmissionApplicationSummary> = emptyList(),
    val total: Int = 0,
    val query: String = "",
    val statusFilter: String = "",
    val selectedApplication: AdmissionApplicationDetail? = null
)

class AdmissionAdminViewModel(
    private val repository: AdmissionAdminRepository?,
    role: String
) : ViewModel() {
    private val allowed = canReadAdmissionsRole(role)
    private val _uiState = MutableStateFlow(
        AdmissionAdminUiState(isConfigured = repository != null && allowed)
    )
    val uiState: StateFlow<AdmissionAdminUiState> = _uiState.asStateFlow()

    fun refresh() {
        val source = repository
        if (!allowed) {
            _uiState.value = _uiState.value.copy(errorMessage = "Your role cannot read admissions records.")
            return
        }
        if (source == null) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Admissions desk is awaiting an approved staging connection. No applicant records have been requested."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val windows = source.windows()
            val page = source.applications(status = _uiState.value.statusFilter.clean(), query = _uiState.value.query.clean())
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                windows = windows.getOrDefault(emptyList()),
                applications = page.getOrNull()?.items ?: emptyList(),
                total = page.getOrNull()?.total ?: 0,
                errorMessage = windows.exceptionOrNull()?.message ?: page.exceptionOrNull()?.message
            )
        }
    }

    fun updateQuery(value: String) {
        _uiState.value = _uiState.value.copy(query = value)
    }

    fun updateStatusFilter(value: String) {
        _uiState.value = _uiState.value.copy(statusFilter = value)
    }

    fun search() = refresh()

    fun openApplication(id: String) {
        val source = repository
        if (!allowed) return
        if (source == null) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Application details are unavailable until the approved staging connection is configured."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isDetailLoading = true, errorMessage = null)
            val result = source.detail(id)
            _uiState.value = _uiState.value.copy(
                isDetailLoading = false,
                selectedApplication = result.getOrNull(),
                errorMessage = result.exceptionOrNull()?.message
            )
        }
    }

    fun closeDetail() {
        _uiState.value = _uiState.value.copy(selectedApplication = null)
    }

    fun clear() {
        _uiState.value = AdmissionAdminUiState(isConfigured = repository != null && allowed)
    }

    private fun String.clean(): String? = trim().takeIf(String::isNotEmpty)
}
