package ph.edu.sfc.connect.ui.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.StudentPortalRepository

data class StudentWorkspaceState(
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val profile: StudentPortalData? = null,
    val schedule: StudentScheduleData? = null,
    val grades: StudentGradesData? = null,
    val attendance: StudentAttendanceData? = null
)

class StudentWorkspaceViewModel(
    private val repository: StudentPortalRepository? = null,
    private val role: String
) : ViewModel() {
    private val isStudent = role == "STUDENT"
    private val _uiState = MutableStateFlow(StudentWorkspaceState(isConfigured = repository != null && isStudent))
    val uiState: StateFlow<StudentWorkspaceState> = _uiState.asStateFlow()

    fun refresh() {
        if (!isStudent) {
            _uiState.value = _uiState.value.copy(errorMessage = "This learning workspace is available only to student accounts.")
            return
        }
        val repo = repository
        if (repo == null) {
            _uiState.value = _uiState.value.copy(
                isConfigured = false,
                errorMessage = "Your personal learning records will appear after a secure, approved school API connection is configured."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val results = coroutineScope {
                val profile = async { repo.loadProfile() }
                val schedule = async { repo.loadSchedule() }
                val grades = async { repo.loadGrades() }
                val attendance = async { repo.loadAttendance() }
                listOf(profile.await(), schedule.await(), grades.await(), attendance.await())
            }
            val failures = results.filter { it.isFailure }
            val current = StudentWorkspaceState(
                isConfigured = true,
                profile = results[0].getOrNull() as? StudentPortalData,
                schedule = results[1].getOrNull() as? StudentScheduleData,
                grades = results[2].getOrNull() as? StudentGradesData,
                attendance = results[3].getOrNull() as? StudentAttendanceData,
                errorMessage = failures.firstOrNull()?.exceptionOrNull()?.message
            )
            _uiState.value = current
        }
    }

    fun clear() {
        _uiState.value = StudentWorkspaceState(isConfigured = repository != null && isStudent)
    }
}
