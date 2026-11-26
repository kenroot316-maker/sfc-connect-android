package ph.edu.sfc.connect.ui.enrollment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.EnrollmentRepository
import ph.edu.sfc.connect.domain.repository.AcademicDataRepository

data class RegistrarUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val query: String = "",
    val levelType: String = "",
    val activeAcademicYearId: String? = null,
    val activeAcademicYearCode: String? = null,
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
    private val academicYearMutex = Mutex()
    private val _state = MutableStateFlow(RegistrarUiState())
    val state: StateFlow<RegistrarUiState> = _state.asStateFlow()

    private suspend fun ensureActiveAcademicYearId(): String? {
        academicYearMutex.lock()
        try {
            _state.value.activeAcademicYearId?.takeIf(String::isNotBlank)?.let { return it }
            val source = academicRepository ?: return null
            val result = source.academicYears()
            val years = result.getOrDefault(emptyList())
            val active = years.firstOrNull { it.isActive } ?: years.firstOrNull()
            if (active == null) {
                _state.value = _state.value.copy(
                    activeAcademicYearId = null,
                    activeAcademicYearCode = null,
                    error = result.exceptionOrNull()?.message ?: "No academic year is configured for this campus."
                )
                return null
            }
            _state.value = _state.value.copy(activeAcademicYearId = active.id, activeAcademicYearCode = active.code)
            return active.id
        } finally {
            academicYearMutex.unlock()
        }
    }

    fun refresh() {
        if (!allowed) { _state.value = _state.value.copy(error = "Your role cannot access registrar records."); return }
        val source = repository ?: run { _state.value = _state.value.copy(error = "Registrar service is unavailable in this session."); return }
        val tab = _state.value.activeTab
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val academicYearId = if (tab == "enrollments" || tab == "candidates") ensureActiveAcademicYearId() else _state.value.activeAcademicYearId
            if ((tab == "enrollments" || tab == "candidates") && academicYearId == null) {
                _state.value = _state.value.copy(loading = false, error = _state.value.error ?: "The active academic year could not be loaded.")
                return@launch
            }
            val query = _state.value.query.trim().ifBlank { null }
            val level = _state.value.levelType.ifBlank { null }
            when (tab) {
                "enrollments" -> {
                    val result = source.enrollments(query, level, academicYearId = academicYearId)
                    _state.value = _state.value.copy(loading = false, enrollments = result.getOrDefault(emptyList()), error = result.exceptionOrNull()?.message)
                }
                "candidates" -> {
                    val result = source.candidates(query, academicYearId)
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
            val yearId = ensureActiveAcademicYearId()
            if (yearId == null) {
                _state.value = _state.value.copy(sections = emptyList(), error = _state.value.error ?: "No active academic year is available.")
                return@launch
            }
            val level = _state.value.levelType.ifBlank { null }
            val result = source.sections(academicYearId = yearId, levelType = level)
            _state.value = _state.value.copy(
                sections = result.getOrDefault(emptyList()),
                error = result.exceptionOrNull()?.message ?: _state.value.error
            )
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
    fun closeSf1() { _state.value = _state.value.copy(sf1 = null) }

    fun exportSf1Csv() {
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
