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
import ph.edu.sfc.connect.domain.model.AdmissionRequirementAdmin
import ph.edu.sfc.connect.domain.model.AdmissionRequirementDraft
import ph.edu.sfc.connect.domain.model.AdmissionRequirementChanges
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
    val selectedApplication: AdmissionApplicationDetail? = null,
    val isMutationBusy: Boolean = false,
    val mutationMessage: String? = null,
    val requirementsWindowId: String? = null,
    val requirements: List<AdmissionRequirementAdmin> = emptyList(),
    val rotatedCampusCode: String? = null
)

class AdmissionAdminViewModel(
    private val repository: AdmissionAdminRepository?,
    role: String
) : ViewModel() {
    private val allowed = canReadAdmissionsRole(role)
    private val canWrite = ph.edu.sfc.connect.data.repository.canWriteAdmissionsRole(role)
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

    fun canWriteActions(): Boolean = canWrite

    fun decideApplication(
        action: String,
        reason: String? = null,
        note: String? = null,
        dueAt: String? = null
    ) {
        val id = _uiState.value.selectedApplication?.id ?: return
        val source = repository ?: return
        if (!canWrite) {
            _uiState.value = _uiState.value.copy(errorMessage = "Only Registrar and authorized administrators can decide applications.")
            return
        }
        if (action !in setOf("ACCEPT", "WAITLIST", "REJECT", "REQUEST_DOCS") ||
            (action == "REJECT" && reason.isNullOrBlank())
        ) {
            _uiState.value = _uiState.value.copy(errorMessage = "A valid decision is required. Rejection must include a family-visible reason.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isMutationBusy = true, mutationMessage = null, errorMessage = null)
            val result = source.decide(id, action, reason, note, null, dueAt)
            result.fold(
                onSuccess = { outcome ->
                    val message = when (action) {
                        "ACCEPT" -> if (outcome.provisionedStudentId != null)
                            "Application accepted. A learner record was created" +
                                (outcome.provisionedStudentName?.let { " for $it" } ?: "") + "."
                        else "Application accepted. The server did not return a provisioned learner ID."
                        "WAITLIST" -> "Application placed on the waitlist."
                        "REJECT" -> "Application rejected. The reason is recorded for the family."
                        else -> "Document request sent to the family."
                    }
                    val detail = source.detail(id)
                    _uiState.value = _uiState.value.copy(
                        isMutationBusy = false,
                        mutationMessage = message,
                        selectedApplication = detail.getOrNull() ?: _uiState.value.selectedApplication,
                        errorMessage = detail.exceptionOrNull()?.message
                    )
                    refresh()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isMutationBusy = false,
                        errorMessage = error.message ?: "The admissions decision could not be saved."
                    )
                }
            )
        }
    }

    fun reopenApplication(reason: String) {
        val id = _uiState.value.selectedApplication?.id ?: return
        val source = repository ?: return
        if (!canWrite) return
        if (reason.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "A reason is required to reopen the application.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isMutationBusy = true, mutationMessage = null, errorMessage = null)
            val result = source.reopen(id, reason)
            result.fold(
                onSuccess = { status ->
                    val detail = source.detail(id)
                    _uiState.value = _uiState.value.copy(
                        isMutationBusy = false,
                        mutationMessage = "Application reopened and returned to $status.",
                        selectedApplication = detail.getOrNull() ?: _uiState.value.selectedApplication,
                        errorMessage = detail.exceptionOrNull()?.message
                    )
                    refresh()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(isMutationBusy = false, errorMessage = error.message ?: "The application could not be reopened.")
                }
            )
        }
    }

    fun updateDocumentStatus(documentId: String, status: String, note: String? = null) {
        val id = _uiState.value.selectedApplication?.id ?: return
        val source = repository ?: return
        if (!canWrite) return
        if (status == "REJECTED" && note.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "A reason shown to the family is required when rejecting a document.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isMutationBusy = true, mutationMessage = null, errorMessage = null)
            val result = source.setDocumentStatus(id, documentId, status, note)
            result.fold(
                onSuccess = { change ->
                    val detail = source.detail(id)
                    _uiState.value = _uiState.value.copy(
                        isMutationBusy = false,
                        mutationMessage = "${change.requirementCode}: ${change.previousStatus} → ${change.status}.",
                        selectedApplication = detail.getOrNull() ?: _uiState.value.selectedApplication,
                        errorMessage = detail.exceptionOrNull()?.message
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(isMutationBusy = false, errorMessage = error.message ?: "The document status could not be updated.")
                }
            )
        }
    }

    fun loadRequirements(windowId: String) {
        val source = repository ?: return
        if (windowId.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isDetailLoading = true, errorMessage = null, requirementsWindowId = windowId)
            val result = source.requirements(windowId)
            _uiState.value = _uiState.value.copy(
                isDetailLoading = false,
                requirements = result.getOrDefault(emptyList()),
                errorMessage = result.exceptionOrNull()?.message
            )
        }
    }

    fun createRequirement(draft: AdmissionRequirementDraft) {
        val source = repository ?: return
        val windowId = _uiState.value.requirementsWindowId ?: return
        if (!canWrite) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isMutationBusy = true, mutationMessage = null, errorMessage = null)
            val result = source.createRequirement(windowId, draft)
            result.fold(
                onSuccess = {
                    val rows = source.requirements(windowId)
                    _uiState.value = _uiState.value.copy(
                        isMutationBusy = false,
                        mutationMessage = "Checklist item created.",
                        requirements = rows.getOrDefault(_uiState.value.requirements),
                        errorMessage = rows.exceptionOrNull()?.message
                    )
                },
                onFailure = { error -> _uiState.value = _uiState.value.copy(isMutationBusy = false, errorMessage = error.message ?: "The requirement could not be created.") }
            )
        }
    }

    fun updateRequirement(requirementId: String, changes: AdmissionRequirementChanges) {
        val source = repository ?: return
        val windowId = _uiState.value.requirementsWindowId ?: return
        if (!canWrite) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isMutationBusy = true, mutationMessage = null, errorMessage = null)
            val result = source.updateRequirement(requirementId, changes)
            result.fold(
                onSuccess = {
                    val rows = source.requirements(windowId)
                    _uiState.value = _uiState.value.copy(
                        isMutationBusy = false,
                        mutationMessage = "Checklist item updated.",
                        requirements = rows.getOrDefault(_uiState.value.requirements),
                        errorMessage = rows.exceptionOrNull()?.message
                    )
                },
                onFailure = { error -> _uiState.value = _uiState.value.copy(isMutationBusy = false, errorMessage = error.message ?: "The requirement could not be updated.") }
            )
        }
    }

    fun deleteRequirement(requirementId: String) {
        val source = repository ?: return
        val windowId = _uiState.value.requirementsWindowId ?: return
        if (!canWrite) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isMutationBusy = true, mutationMessage = null, errorMessage = null)
            val result = source.deleteRequirement(requirementId)
            result.fold(
                onSuccess = {
                    val rows = source.requirements(windowId)
                    _uiState.value = _uiState.value.copy(
                        isMutationBusy = false,
                        mutationMessage = "Checklist item deleted.",
                        requirements = rows.getOrDefault(_uiState.value.requirements),
                        errorMessage = rows.exceptionOrNull()?.message
                    )
                },
                onFailure = { error -> _uiState.value = _uiState.value.copy(isMutationBusy = false, errorMessage = error.message ?: "The requirement could not be deleted. If applications already use it, retire it instead.") }
            )
        }
    }

    fun rotateCampusCode() {
        val source = repository ?: return
        if (!canWrite) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isMutationBusy = true, mutationMessage = null, errorMessage = null, rotatedCampusCode = null)
            val result = source.rotateCampusCode()
            result.fold(
                onSuccess = { rotation ->
                    _uiState.value = _uiState.value.copy(
                        isMutationBusy = false,
                        rotatedCampusCode = rotation.admissionCode,
                        windows = _uiState.value.windows.map { it.copy(campusCode = rotation.admissionCode) },
                        mutationMessage = "The previous admission code has been retired. Share the new code with families."
                    )
                },
                onFailure = { error -> _uiState.value = _uiState.value.copy(isMutationBusy = false, errorMessage = error.message ?: "The admission code could not be rotated.") }
            )
        }
    }

    fun dismissRotatedCode() {
        _uiState.value = _uiState.value.copy(rotatedCampusCode = null)
    }

    fun closeDetail() {
        _uiState.value = _uiState.value.copy(selectedApplication = null)
    }

    fun clear() {
        _uiState.value = AdmissionAdminUiState(isConfigured = repository != null && allowed)
    }

    private fun String.clean(): String? = trim().takeIf(String::isNotEmpty)
}
