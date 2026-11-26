package ph.edu.sfc.connect.ui.enrollment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.EnrollmentRepository
import ph.edu.sfc.connect.domain.repository.AcademicDataRepository

data class RegistrarUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val query: String = "",
    val levelType: String = "",
    val directory: List<LearnerDirectoryItem> = emptyList(),
    val enrollments: List<EnrollmentRecord> = emptyList(),
    val candidates: List<EnrollmentCandidate> = emptyList(),
    val selectedLearner: LearnerProfile? = null,
    val sf1: Sf1Report? = null,
    val sectionIdInput: String = "",
    val activeTab: String = "directory",
    val sections: List<ph.edu.sfc.connect.domain.model.AcademicSection> = emptyList(),
    val writeBusy: Boolean = false,
    val writeMessage: String? = null,
    val sf1CsvContent: String? = null
)

class RegistrarViewModel(private val repository: EnrollmentRepository?, private val academicRepository: AcademicDataRepository?, private val role: String) : ViewModel() {
    private val allowed = role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")
    private val canWrite = role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR")
    private val _state = MutableStateFlow(RegistrarUiState())
    val state: StateFlow<RegistrarUiState> = _state.asStateFlow()

    fun refresh() {
        if (!allowed) { _state.value = _state.value.copy(error = "Your role cannot access registrar records."); return }
        val source = repository ?: run { _state.value = _state.value.copy(error = "Registrar service is unavailable in this session."); return }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val query = _state.value.query.trim().ifBlank { null }
            val level = _state.value.levelType.ifBlank { null }
            when (_state.value.activeTab) {
                "enrollments" -> {
                    val result = source.enrollments(query, level)
                    _state.value = _state.value.copy(loading = false, enrollments = result.getOrDefault(emptyList()), error = result.exceptionOrNull()?.message)
                }
                "candidates" -> {
                    val result = source.candidates(query)
                    _state.value = _state.value.copy(loading = false, candidates = result.getOrDefault(emptyList()), error = result.exceptionOrNull()?.message)
                }
                else -> {
                    val result = source.directory(query, level)
                    _state.value = _state.value.copy(loading = false, directory = result.getOrDefault(emptyList()), error = result.exceptionOrNull()?.message)
                }
            }
        }
    }

    fun updateQuery(value: String) { _state.value = _state.value.copy(query = value) }
    fun updateLevel(value: String) { _state.value = _state.value.copy(levelType = value, sectionIdInput = ""); loadSections() }
    fun selectTab(value: String) { _state.value = _state.value.copy(activeTab = value); refresh() }
    fun openLearner(id: String) {
        val source = repository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = source.profile(id)
            _state.value = _state.value.copy(loading = false, selectedLearner = result.getOrNull(), error = result.exceptionOrNull()?.message)
        }
    }
    fun closeLearner() { _state.value = _state.value.copy(selectedLearner = null, sf1 = null) }
    fun updateSectionId(value: String) { _state.value = _state.value.copy(sectionIdInput = value) }
    fun loadSections() {
        val source = academicRepository ?: return
        viewModelScope.launch {
            val result = source.sections(levelType = _state.value.levelType.ifBlank { null })
            _state.value = _state.value.copy(sections = result.getOrDefault(emptyList()), error = result.exceptionOrNull()?.message ?: _state.value.error)
        }
    }
    fun loadSf1(sectionId: String = _state.value.sectionIdInput) {
        val source = repository ?: return
        if (sectionId.isBlank()) { _state.value = _state.value.copy(error = "Enter a valid section ID to load the DepEd SF1 register."); return }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = source.sf1(sectionId.trim())
            _state.value = _state.value.copy(loading = false, sf1 = result.getOrNull(), error = result.exceptionOrNull()?.message)
        }
    }
    fun closeSf1() { _state.value = _state.value.copy(sf1 = null) }\n\n    fun exportSf1Csv() {
        val source = repository ?: return
        val sectionId = _state.value.sectionIdInput
        if (sectionId.isBlank()) { _state.value = _state.value.copy(error = "Choose a section before exporting SF1."); return }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, writeMessage = null, sf1CsvContent = null)
            val result = source.sf1Csv(sectionId)
            _state.value = _state.value.copy(
                loading = false,
                sf1CsvContent = result.getOrNull(),
                error = result.exceptionOrNull()?.message
            )
        }
    }

    fun finishSf1CsvExport(saved: Boolean) {
        _state.value = _state.value.copy(
            sf1CsvContent = null,
            writeMessage = if (saved) "SF1 CSV file saved." else "SF1 CSV export was cancelled or could not be saved."
        )
    }



    fun enrollCandidate(studentId: String, sectionId: String) {
        if (!canWrite) { _state.value = _state.value.copy(error = "Only Registrar and campus/network administrators can enroll learners."); return }
        val source = repository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(writeBusy = true, writeMessage = null, error = null)
            val result = source.createEnrollment(studentId, sectionId)
            _state.value = _state.value.copy(writeBusy = false, writeMessage = result.getOrNull()?.let { "Enrollment created for ${it.learnerName}." }, error = result.exceptionOrNull()?.message)
            if (result.isSuccess) refresh()
        }
    }

    fun changeEnrollmentStatus(enrollmentId: String, status: String) {
        if (!canWrite) { _state.value = _state.value.copy(error = "Your role cannot change enrollment status."); return }
        val source = repository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(writeBusy = true, writeMessage = null, error = null)
            val result = source.updateEnrollment(enrollmentId, status = status, note = "Updated through SFC Connect registrar workspace")
            _state.value = _state.value.copy(writeBusy = false, writeMessage = result.getOrNull()?.let { "Enrollment status updated to ${it.status}." }, error = result.exceptionOrNull()?.message)
            if (result.isSuccess) refresh()
        }
    }

    fun batchEnrollCandidates(studentIds: List<String>, sectionId: String) {
        if (!canWrite) { _state.value = _state.value.copy(error = "Your role cannot enroll learners."); return }
        if (studentIds.isEmpty() || sectionId.isBlank()) { _state.value = _state.value.copy(error = "Select learners and a destination section."); return }
        val source = repository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(writeBusy = true, writeMessage = null, error = null)
            val result = source.batchEnroll(studentIds, sectionId)
            _state.value = _state.value.copy(
                writeBusy = false,
                writeMessage = result.getOrNull()?.let {
                    val summary = "Batch complete for ${it.sectionName}: ${it.createdCount} enrolled, ${it.skipped.size} skipped."
                    val reasons = it.skipped.take(3).joinToString("\n")
                    val remaining = (it.skipped.size - 3).coerceAtLeast(0)
                    summary + if (reasons.isNotBlank()) "\nSkipped details:\n" + reasons +
                        if (remaining > 0) "\n…and $remaining more." else "" else ""
                },
                error = result.exceptionOrNull()?.message
            )
            if (result.isSuccess) refresh()
        }
    }

    fun reassignEnrollment(enrollmentId: String, sectionId: String) {
        if (!canWrite) { _state.value = _state.value.copy(error = "Your role cannot reassign learners."); return }
        if (sectionId.isBlank()) { _state.value = _state.value.copy(error = "Choose a destination section."); return }
        val source = repository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(writeBusy = true, writeMessage = null, error = null)
            val result = source.updateEnrollment(
                enrollmentId,
                sectionId = sectionId,
                note = "Section reassignment through SFC Connect registrar workspace"
            )
            _state.value = _state.value.copy(
                writeBusy = false,
                writeMessage = result.getOrNull()?.let { "Learner reassigned to ${it.sectionName}." },
                error = result.exceptionOrNull()?.message
            )
            if (result.isSuccess) refresh()
        }
    }

    fun canWriteRecords(): Boolean = canWrite
}
