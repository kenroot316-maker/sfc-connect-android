package ph.edu.sfc.connect.ui.grading

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.data.remote.grading.GradeSheetDto
import ph.edu.sfc.connect.domain.model.AcademicLoad
import ph.edu.sfc.connect.domain.repository.AcademicDataRepository
import ph.edu.sfc.connect.domain.repository.GradeEntry
import ph.edu.sfc.connect.domain.repository.GradingRepository

data class FacultyGradebookUiState(
    val loads: List<AcademicLoad> = emptyList(),
    val selectedLoad: AcademicLoad? = null,
    val sheet: GradeSheetDto? = null,
    val scoreInputs: Map<String, String> = emptyMap(),
    val originalInputs: Map<String, String> = emptyMap(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isFinalizing: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class FacultyGradebookViewModel(
    private val academicRepository: AcademicDataRepository?,
    private val gradingRepository: GradingRepository?,
    private val role: String
) : ViewModel() {
    val canWrite: Boolean = role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "FACULTY")
    private val _uiState = MutableStateFlow(FacultyGradebookUiState())
    val uiState: StateFlow<FacultyGradebookUiState> = _uiState.asStateFlow()

    fun refresh() {
        val academic = academicRepository
        if (academic == null || gradingRepository == null) {
            _uiState.value = _uiState.value.copy(errorMessage = "The gradebook is not connected to the selected school API.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            academic.loads(mine = if (role == "FACULTY") true else null).fold(
                onSuccess = { rows ->
                    val current = _uiState.value.selectedLoad
                    val selected = current?.let { item -> rows.firstOrNull { it.id == item.id } } ?: rows.firstOrNull()
                    _uiState.value = _uiState.value.copy(loads = rows, selectedLoad = selected)
                    if (selected != null) loadSheet(selected)
                    else _uiState.value = _uiState.value.copy(isLoading = false, sheet = null)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = error.message ?: "Unable to load teaching loads.")
                }
            )
        }
    }

    fun selectLoad(load: AcademicLoad) {
        if (_uiState.value.isSaving || _uiState.value.isFinalizing) return
        _uiState.value = _uiState.value.copy(selectedLoad = load, sheet = null, scoreInputs = emptyMap(), originalInputs = emptyMap())
        loadSheet(load)
    }

    private fun loadSheet(load: AcademicLoad) {
        val repository = gradingRepository ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            repository.sheet(load.id).fold(
                onSuccess = { sheet ->
                    val components = if (sheet.scope?.isBasicEd == true) listOf("WW", "PT", "QA") else listOf("FINAL")
                    val inputs = buildMap {
                        sheet.rows.forEach { row ->
                            components.forEach { component ->
                                val raw = if (component == "FINAL") row.finalGrade?.raw else row.components[component]?.raw
                                put(cellKey(row.enrollmentId, component), raw?.let(::formatScore).orEmpty())
                            }
                        }
                    }
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        sheet = sheet,
                        scoreInputs = inputs,
                        originalInputs = inputs,
                        errorMessage = null
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(isLoading = false, sheet = null,
                        errorMessage = error.message ?: "Unable to load this grade sheet.")
                }
            )
        }
    }

    fun updateScore(enrollmentId: String, component: String, value: String) {
        _uiState.value = _uiState.value.copy(
            scoreInputs = _uiState.value.scoreInputs + (cellKey(enrollmentId, component) to value),
            errorMessage = null,
            successMessage = null
        )
    }

    fun saveScores() {
        val current = _uiState.value
        val load = current.selectedLoad ?: return
        val sheet = current.sheet ?: return
        if (!canWrite) return
        if (sheet.locked) {
            _uiState.value = current.copy(errorMessage = "This class record is locked. Follow the school unlock-request process before editing.")
            return
        }
        val components = if (sheet.scope?.isBasicEd == true) listOf("WW", "PT", "QA") else listOf("FINAL")
        val entries = mutableListOf<GradeEntry>()
        sheet.rows.forEach { row ->
            components.forEach { component ->
                val key = cellKey(row.enrollmentId, component)
                val rawText = current.scoreInputs[key].orEmpty().trim()
                if (rawText != current.originalInputs[key].orEmpty()) {
                    val base = if (component == "FINAL") row.finalGrade?.base else row.components[component]?.base
                    val baseScore = base ?: 100.0
                    val rawScore = if (rawText.isEmpty()) null else rawText.toDoubleOrNull()
                        ?: run {
                            _uiState.value = current.copy(errorMessage = "Enter a valid numeric score for every changed cell.")
                            return
                        }
                    if (rawScore != null && (rawScore < 0 || rawScore > baseScore)) {
                        _uiState.value = current.copy(errorMessage = "A score must be between 0 and " + baseScore + ".")
                        return
                    }
                    entries += GradeEntry(row.enrollmentId, component, rawScore, baseScore)
                }
            }
        }
        if (entries.isEmpty()) {
            _uiState.value = current.copy(errorMessage = "There are no score changes to save.")
            return
        }
        val repository = gradingRepository ?: return
        viewModelScope.launch {
            _uiState.value = current.copy(isSaving = true, errorMessage = null, successMessage = null)
            repository.saveScores(load.id, entries).fold(
                onSuccess = { result ->
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        successMessage = "Scores saved. " + result.saved + " score(s) updated; " + result.cleared + " cleared."
                    )
                    loadSheet(load)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(isSaving = false,
                        errorMessage = error.message ?: "Scores could not be saved.")
                }
            )
        }
    }

    fun finalizeGrades() {
        val current = _uiState.value
        val load = current.selectedLoad ?: return
        if (!canWrite || current.sheet?.locked == true) return
        val repository = gradingRepository ?: return
        viewModelScope.launch {
            _uiState.value = current.copy(isFinalizing = true, errorMessage = null, successMessage = null)
            repository.finalize(load.id).fold(
                onSuccess = { result ->
                    val finalized = result.get("finalized")?.asJsonArray?.size() ?: 0
                    val skipped = result.get("skipped")?.asJsonArray?.size() ?: 0
                    _uiState.value = _uiState.value.copy(
                        isFinalizing = false,
                        successMessage = "Grade finalization completed. " + finalized + " learner(s) finalized; " + skipped + " skipped by school grading rules."
                    )
                    loadSheet(load)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(isFinalizing = false,
                        errorMessage = error.message ?: "Grades could not be finalized.")
                }
            )
        }
    }

    private fun cellKey(enrollmentId: String, component: String) = enrollmentId + ":" + component
    private fun formatScore(value: Double) = if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}
