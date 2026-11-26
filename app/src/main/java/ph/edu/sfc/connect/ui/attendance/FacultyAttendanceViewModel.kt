package ph.edu.sfc.connect.ui.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.data.remote.attendance.AttendanceRosterDto
import ph.edu.sfc.connect.domain.model.AcademicLoad
import ph.edu.sfc.connect.domain.repository.AcademicDataRepository
import ph.edu.sfc.connect.domain.repository.AttendanceRepository

data class FacultyAttendanceUiState(
    val loads: List<AcademicLoad> = emptyList(),
    val selectedLoad: AcademicLoad? = null,
    val roster: AttendanceRosterDto? = null,
    val statuses: Map<String, String> = emptyMap(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class FacultyAttendanceViewModel(
    private val academicRepository: AcademicDataRepository?,
    private val attendanceRepository: AttendanceRepository?,
    private val role: String
) : ViewModel() {
    private val _uiState = MutableStateFlow(FacultyAttendanceUiState())
    val uiState: StateFlow<FacultyAttendanceUiState> = _uiState.asStateFlow()

    fun refresh() {
        if (role != "FACULTY") {
            _uiState.value = _uiState.value.copy(errorMessage = "Attendance tools are available to faculty accounts.")
            return
        }
        val academic = academicRepository
        val attendance = attendanceRepository
        if (academic == null || attendance == null) {
            _uiState.value = _uiState.value.copy(errorMessage = "Attendance is not connected to the selected school API.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            academic.loads(mine = true).fold(
                onSuccess = { rows ->
                    val selected = _uiState.value.selectedLoad?.let { current ->
                        rows.firstOrNull { it.id == current.id }
                    } ?: rows.firstOrNull()
                    _uiState.value = _uiState.value.copy(loads = rows, selectedLoad = selected)
                    if (selected != null) loadRoster(selected)
                    else _uiState.value = _uiState.value.copy(isLoading = false, roster = null, statuses = emptyMap())
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Unable to load assigned classes."
                    )
                }
            )
        }
    }

    fun selectLoad(load: AcademicLoad) {
        if (_uiState.value.isSaving) return
        _uiState.value = _uiState.value.copy(selectedLoad = load, roster = null, statuses = emptyMap(), successMessage = null)
        loadRoster(load)
    }

    private fun loadRoster(load: AcademicLoad) {
        val repository = attendanceRepository ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            repository.roster(load.id, todayManila()).fold(
                onSuccess = { roster ->
                    val savedStatuses = roster.rows.mapNotNull { row ->
                        row.status?.let { row.enrollmentId to it }
                    }.toMap()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        roster = roster,
                        statuses = savedStatuses,
                        errorMessage = null
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        roster = null,
                        errorMessage = error.message ?: "Unable to load this class attendance roster."
                    )
                }
            )
        }
    }

    fun setStatus(enrollmentId: String, status: String) {
        _uiState.value = _uiState.value.copy(
            statuses = _uiState.value.statuses + (enrollmentId to status),
            errorMessage = null,
            successMessage = null
        )
    }

    fun saveAttendance() {
        val current = _uiState.value
        val load = current.selectedLoad ?: return
        val roster = current.roster ?: return
        if (roster.isFuture) {
            _uiState.value = current.copy(errorMessage = "Attendance cannot be saved for a future date.")
            return
        }
        val records = current.statuses.map { it.key to it.value }
        if (records.isEmpty()) {
            _uiState.value = current.copy(errorMessage = "Mark at least one learner before saving.")
            return
        }
        val repository = attendanceRepository ?: return
        viewModelScope.launch {
            _uiState.value = current.copy(isSaving = true, errorMessage = null, successMessage = null)
            repository.mark(load.id, roster.date.ifBlank { todayManila() }, records).fold(
                onSuccess = { result ->
                    val count = result.created + result.updated
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        successMessage = "Attendance saved. " + count + " learner record(s) updated.",
                        errorMessage = null
                    )
                    loadRoster(load)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "Attendance could not be saved."
                    )
                }
            )
        }
    }

    private fun todayManila(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Manila")
        }.format(Date())
}
