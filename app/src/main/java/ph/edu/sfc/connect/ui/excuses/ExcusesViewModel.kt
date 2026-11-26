package ph.edu.sfc.connect.ui.excuses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.data.remote.excuses.ExcuseLetterDto
import ph.edu.sfc.connect.data.remote.excuses.ExcuseSummaryDto
import ph.edu.sfc.connect.domain.model.ParentChildSummary
import ph.edu.sfc.connect.domain.repository.ExcusesRepository
import ph.edu.sfc.connect.domain.repository.ParentPortalRepository

data class ExcusesUiState(
    val isParent: Boolean = false,
    val isReviewer: Boolean = false,
    val children: List<ParentChildSummary> = emptyList(),
    val selectedChildId: String? = null,
    val letters: List<ExcuseLetterDto> = emptyList(),
    val summary: ExcuseSummaryDto? = null,
    val date: String = LocalDate.now(ZoneId.of("Asia/Manila")).toString(),
    val reason: String = "",
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val isDeciding: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class ExcusesViewModel(
    private val repository: ExcusesRepository?,
    private val parentRepository: ParentPortalRepository?,
    private val role: String
) : ViewModel() {
    private val isParent = role == "PARENT"
    private val isReviewer = role in setOf("FACULTY", "REGISTRAR", "PRINCIPAL", "DEAN", "CAMPUS_ADMIN", "SUPER_ADMIN")
    private val _uiState = MutableStateFlow(
        ExcusesUiState(
            isParent = isParent,
            isReviewer = isReviewer,
            selectedChildId = null
        )
    )
    val uiState: StateFlow<ExcusesUiState> = _uiState.asStateFlow()

    fun refresh() {
        viewModelScope.launch { refreshContent(preserveMessages = false) }
    }

    private suspend fun refreshContent(preserveMessages: Boolean) {
        val repo = repository
        if (repo == null || (!isParent && !isReviewer)) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = "Excuse letters are not available for this account."
            )
            return
        }
        val previous = _uiState.value
        _uiState.value = previous.copy(
            isLoading = true,
            errorMessage = null,
            successMessage = if (preserveMessages) previous.successMessage else null
        )
        var children = previous.children
        var childLoadError: String? = null
        if (isParent) {
            parentRepository?.loadChildren()?.fold(
                onSuccess = { children = it },
                onFailure = { error -> childLoadError = error.message }
            )
        }
        val lettersResult = if (isParent) repo.loadMyLetters() else repo.loadReviewQueue()
        val summaryResult = repo.loadSummary()
        lettersResult.fold(
            onSuccess = { result ->
                _uiState.value = _uiState.value.copy(
                    children = children,
                    selectedChildId = _uiState.value.selectedChildId
                        ?.takeIf { id -> children.any { it.id == id } }
                        ?: children.firstOrNull()?.id,
                    letters = result.items,
                    summary = summaryResult.getOrNull(),
                    isLoading = false,
                    errorMessage = childLoadError
                )
            },
            onFailure = { error ->
                _uiState.value = _uiState.value.copy(
                    children = children,
                    summary = summaryResult.getOrNull(),
                    isLoading = false,
                    errorMessage = error.message ?: childLoadError ?: "Unable to load excuse letters."
                )
            }
        )
    }

    fun selectChild(id: String) {
        if (childrenContain(id)) _uiState.value = _uiState.value.copy(selectedChildId = id)
    }

    private fun childrenContain(id: String): Boolean = _uiState.value.children.any { it.id == id }

    fun setDate(value: String) {
        _uiState.value = _uiState.value.copy(date = value, errorMessage = null, successMessage = null)
    }

    fun setReason(value: String) {
        _uiState.value = _uiState.value.copy(reason = value.take(1000), errorMessage = null, successMessage = null)
    }

    fun submit() {
        if (!isParent) return
        val current = _uiState.value
        val childId = current.selectedChildId ?: run {
            _uiState.value = current.copy(errorMessage = "Select one of your linked children.")
            return
        }
        val reason = current.reason.trim()
        if (reason.isBlank()) {
            _uiState.value = current.copy(errorMessage = "Please explain the reason for the absence.")
            return
        }
        if (runCatching { LocalDate.parse(current.date) }.isFailure) {
            _uiState.value = current.copy(errorMessage = "Choose a valid absence date.")
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            _uiState.value = current.copy(isSubmitting = true, errorMessage = null, successMessage = null)
            repo.submit(childId, current.date, reason).fold(
                onSuccess = { letter ->
                    _uiState.value = _uiState.value.copy(isSubmitting = false, reason = "")
                    refreshContent(preserveMessages = true)
                    _uiState.value = _uiState.value.copy(
                        successMessage = "Excuse letter submitted for " + letter.studentName + ". It is awaiting school review."
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        errorMessage = error.message ?: "The excuse letter could not be submitted."
                    )
                }
            )
        }
    }

    fun decide(letterId: String, status: String, note: String?) {
        if (!isReviewer) return
        val repo = repository ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isDeciding = true, errorMessage = null, successMessage = null)
            repo.decide(letterId, status, note).fold(
                onSuccess = { result ->
                    val updated = if (status == "APPROVED") {
                        "Excuse approved. " + result.attendanceUpdated + " attendance record(s) updated."
                    } else {
                        "Excuse letter rejected. The parent will see the decision in their account."
                    }
                    _uiState.value = _uiState.value.copy(isDeciding = false)
                    refreshContent(preserveMessages = true)
                    _uiState.value = _uiState.value.copy(successMessage = updated)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isDeciding = false,
                        errorMessage = error.message ?: "The decision could not be saved."
                    )
                }
            )
        }
    }
}
