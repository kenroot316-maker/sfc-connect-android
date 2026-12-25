package ph.edu.sfc.connect.ui.admin.governance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.AuditEntry
import ph.edu.sfc.connect.domain.model.GovernedCampus
import ph.edu.sfc.connect.domain.model.NetworkSummary
import ph.edu.sfc.connect.domain.repository.AdminGovernanceRepository

data class AdminGovernanceUiState(
    val isConfigured: Boolean = false,
    val isLoadingNetwork: Boolean = false,
    val isLoadingCampuses: Boolean = false,
    val isLoadingAudit: Boolean = false,
    val isUpdatingCampus: Boolean = false,
    val isExportingAudit: Boolean = false,
    val networkSummary: NetworkSummary? = null,
    val campuses: List<GovernedCampus> = emptyList(),
    val selectedCampus: GovernedCampus? = null,
    val auditEntries: List<AuditEntry> = emptyList(),
    val auditQuery: String = "",
    val auditEntity: String = "",
    val auditAction: String = "",
    val auditCampusId: String = "",
    val errorMessage: String? = null,
    val actionMessage: String? = null,
    val exportedCsv: String? = null
)

class AdminGovernanceViewModel(
    private val repository: AdminGovernanceRepository?,
    private val role: String,
    private val ownCampusId: String?
) : ViewModel() {
    val canViewNetwork = role in setOf("SUPER_ADMIN", "HR_OFFICER")
    val canViewCampusDirectory = role in setOf("SUPER_ADMIN", "HR_OFFICER")
    val canViewOwnCampus = role == "CAMPUS_ADMIN"
    val canEditCampus = role == "SUPER_ADMIN"
    val canViewAudit = role in setOf("SUPER_ADMIN", "HR_OFFICER", "CAMPUS_ADMIN", "PRINCIPAL")
    val canFilterAuditByCampus = role in setOf("SUPER_ADMIN", "HR_OFFICER")

    private val _uiState = MutableStateFlow(AdminGovernanceUiState(isConfigured = repository != null))
    val uiState: StateFlow<AdminGovernanceUiState> = _uiState.asStateFlow()

    fun refresh() {
        val source = repository
        if (source == null) {
            _uiState.value = _uiState.value.copy(
                isConfigured = false,
                errorMessage = "Governance information requires an online school API session."
            )
            return
        }
        _uiState.value = _uiState.value.copy(
            isConfigured = true,
            errorMessage = null,
            actionMessage = null
        )
        if (canViewNetwork) {
            _uiState.value = _uiState.value.copy(isLoadingNetwork = true)
            viewModelScope.launch {
                source.loadNetworkSummary().fold(
                    onSuccess = { summary ->
                        _uiState.value = _uiState.value.copy(
                            isLoadingNetwork = false,
                            networkSummary = summary
                        )
                    },
                    onFailure = { error ->
                        _uiState.value = _uiState.value.copy(
                            isLoadingNetwork = false,
                            errorMessage = error.message ?: "Unable to load the network summary."
                        )
                    }
                )
            }
        }
        when {
            canViewCampusDirectory -> {
                _uiState.value = _uiState.value.copy(isLoadingCampuses = true)
                viewModelScope.launch {
                    source.listCampuses().fold(
                        onSuccess = { rows ->
                            _uiState.value = _uiState.value.copy(
                                isLoadingCampuses = false,
                                campuses = rows
                            )
                        },
                        onFailure = { error ->
                            _uiState.value = _uiState.value.copy(
                                isLoadingCampuses = false,
                                errorMessage = error.message ?: "Unable to load campuses."
                            )
                        }
                    )
                }
            }
            canViewOwnCampus -> {
                ownCampusId?.takeIf(String::isNotBlank)?.let { openCampus(it) }
            }
        }
        if (canViewAudit) searchAudit()
    }

    fun openCampus(campusId: String) {
        // Role boundary is enforced first: a Campus Admin may only ever open the
        // campus their account is assigned to, even when no API session exists.
        if (role == "CAMPUS_ADMIN" && campusId != ownCampusId) {
            _uiState.value = _uiState.value.copy(errorMessage = "Campus administrators can only open their assigned campus.")
            return
        }
        val source = repository ?: return
        viewModelScope.launch {
            source.loadCampusDetail(campusId).fold(
                onSuccess = { campus -> _uiState.value = _uiState.value.copy(selectedCampus = campus, errorMessage = null) },
                onFailure = { error -> _uiState.value = _uiState.value.copy(errorMessage = error.message ?: "Unable to load campus detail.") }
            )
        }
    }

    fun closeCampusDetail() {
        if (canViewOwnCampus) return
        if (!_uiState.value.isUpdatingCampus) {
            _uiState.value = _uiState.value.copy(selectedCampus = null)
        }
    }

    fun updateCampus(name: String, faithFormationEnabled: Boolean, levelTypes: Set<String>) {
        val source = repository ?: return
        val selected = _uiState.value.selectedCampus ?: return
        if (!canEditCampus || _uiState.value.isUpdatingCampus) return
        val cleanName = name.trim()
        if (cleanName.isBlank() || cleanName.length > 120) {
            _uiState.value = _uiState.value.copy(errorMessage = "Campus name must be between 1 and 120 characters.")
            return
        }
        val validLevels = setOf("JHS", "SHS", "COLLEGE")
        if (levelTypes.any { it !in validLevels }) {
            _uiState.value = _uiState.value.copy(errorMessage = "Choose only JHS, SHS or COLLEGE.")
            return
        }
        _uiState.value = _uiState.value.copy(isUpdatingCampus = true, errorMessage = null, actionMessage = null)
        viewModelScope.launch {
            source.updateCampus(selected.id, cleanName, faithFormationEnabled, levelTypes.toList()).fold(
                onSuccess = { updated ->
                    _uiState.value = _uiState.value.copy(
                        isUpdatingCampus = false,
                        selectedCampus = updated.copy(counts = selected.counts),
                        campuses = _uiState.value.campuses.map { if (it.id == updated.id) updated.copy(counts = it.counts) else it },
                        actionMessage = "Campus settings saved. The school service recorded the change in its audit trail.",
                        errorMessage = null
                    )
                    // Refresh network totals because level and campus changes can alter displayed configuration.
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isUpdatingCampus = false,
                        errorMessage = error.message ?: "Unable to save campus settings."
                    )
                }
            )
        }
    }

    fun updateAuditQuery(value: String) {
        _uiState.value = _uiState.value.copy(auditQuery = value.take(120))
    }

    fun updateAuditEntity(value: String) {
        _uiState.value = _uiState.value.copy(auditEntity = value.take(80))
    }

    fun updateAuditAction(value: String) {
        _uiState.value = _uiState.value.copy(auditAction = value.take(80))
    }

    fun updateAuditCampus(value: String) {
        if (!canFilterAuditByCampus) return
        _uiState.value = _uiState.value.copy(auditCampusId = value)
    }

    fun searchAudit() {
        val source = repository ?: return
        if (!canViewAudit || _uiState.value.isLoadingAudit) return
        val filters = _uiState.value
        _uiState.value = filters.copy(isLoadingAudit = true, errorMessage = null)
        viewModelScope.launch {
            source.listAudit(
                query = filters.auditQuery,
                entity = filters.auditEntity,
                action = filters.auditAction,
                campusId = filters.auditCampusId.takeIf(String::isNotBlank),
                limit = 300
            ).fold(
                onSuccess = { rows ->
                    _uiState.value = _uiState.value.copy(isLoadingAudit = false, auditEntries = rows)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoadingAudit = false,
                        errorMessage = error.message ?: "Unable to load the audit feed."
                    )
                }
            )
        }
    }

    fun exportAudit() {
        val source = repository ?: return
        if (!canViewAudit || _uiState.value.isExportingAudit) return
        val filters = _uiState.value
        _uiState.value = filters.copy(isExportingAudit = true, errorMessage = null, exportedCsv = null)
        viewModelScope.launch {
            source.exportAuditCsv(
                query = filters.auditQuery,
                entity = filters.auditEntity,
                action = filters.auditAction,
                campusId = filters.auditCampusId.takeIf(String::isNotBlank)
            ).fold(
                onSuccess = { csv ->
                    _uiState.value = _uiState.value.copy(isExportingAudit = false, exportedCsv = csv)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isExportingAudit = false,
                        errorMessage = error.message ?: "Unable to export audit records."
                    )
                }
            )
        }
    }

    fun clearExportedCsv() {
        _uiState.value = _uiState.value.copy(exportedCsv = null)
    }

    fun clear() {
        _uiState.value = AdminGovernanceUiState(isConfigured = repository != null)
    }
}
