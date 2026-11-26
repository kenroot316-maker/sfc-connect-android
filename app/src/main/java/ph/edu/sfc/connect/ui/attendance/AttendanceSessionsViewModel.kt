package ph.edu.sfc.connect.ui.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.data.remote.attendance.AttendanceOpenSessionRequestDto
import ph.edu.sfc.connect.data.remote.attendance.AttendanceSessionBoardDto
import ph.edu.sfc.connect.data.remote.attendance.AttendanceSessionListItemDto
import ph.edu.sfc.connect.data.remote.attendance.AttendanceSessionListDto
import ph.edu.sfc.connect.data.remote.attendance.AttendanceScanLogDto
import ph.edu.sfc.connect.domain.model.AcademicLoad
import ph.edu.sfc.connect.domain.model.AcademicSection
import ph.edu.sfc.connect.domain.repository.AcademicDataRepository
import ph.edu.sfc.connect.domain.repository.AttendanceRepository
import ph.edu.sfc.connect.data.repository.canReadAttendanceSessionRole
import ph.edu.sfc.connect.data.repository.canWriteAttendanceSessionRole

enum class AttendanceSessionSource { CLASS_LOAD, HOMEROOM_SECTION }

data class AttendanceSessionsUiState(
    val date: String = todayManilaDate(),
    val source: AttendanceSessionSource = AttendanceSessionSource.CLASS_LOAD,
    val loads: List<AcademicLoad> = emptyList(),
    val sections: List<AcademicSection> = emptyList(),
    val selectedLoadId: String? = null,
    val selectedSectionId: String? = null,
    val startsAt: String = "",
    val endsAt: String = "",
    val graceMinutes: String = "15",
    val sessions: List<AttendanceSessionListItemDto> = emptyList(),
    val board: AttendanceSessionBoardDto? = null,
    val scanLog: AttendanceScanLogDto? = null,
    val scannerValue: String = "",
    val scanKind: String = "IN",
    val loading: Boolean = false,
    val opening: Boolean = false,
    val scanning: Boolean = false,
    val closing: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val scanApplied: Boolean? = null
)

class AttendanceSessionsViewModel(
    private val academicRepository: AcademicDataRepository?,
    private val attendanceRepository: AttendanceRepository?,
    private val role: String
) : ViewModel() {
    private val _state = MutableStateFlow(AttendanceSessionsUiState())
    val state: StateFlow<AttendanceSessionsUiState> = _state.asStateFlow()

    fun canAccess(): Boolean = canReadAttendanceSessionRole(role)
    fun canWrite(): Boolean = canWriteAttendanceSessionRole(role)

    fun refresh() {
        if (!canAccess()) {
            _state.value = _state.value.copy(error = "Your role cannot access attendance sessions.")
            return
        }
        val academic = academicRepository
        val attendance = attendanceRepository
        if (academic == null || attendance == null) {
            _state.value = _state.value.copy(loading = false, error = "Attendance sessions are not connected to the selected school API.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, message = null)
            val yearsResult = academic.academicYears()
            val years = yearsResult.getOrDefault(emptyList())
            val activeYear = years.firstOrNull { it.isActive } ?: years.firstOrNull()
            val sectionsResult = academic.sections(academicYearId = activeYear?.id)
            val sections = sectionsResult.getOrDefault(emptyList())
            val loadsResult = academic.loads(mine = role == "FACULTY")
            val sectionNames = sections.map { it.name }.toSet()
            val loads = loadsResult.getOrDefault(emptyList()).filter { it.sectionName == null || it.sectionName in sectionNames }
            val current = _state.value
            val selectedLoad = loads.firstOrNull { it.id == current.selectedLoadId } ?: loads.firstOrNull()
            val selectedSection = sections.firstOrNull { it.id == current.selectedSectionId } ?: sections.firstOrNull()
            _state.value = current.copy(
                loads = loads,
                sections = sections,
                selectedLoadId = selectedLoad?.id,
                selectedSectionId = selectedSection?.id,
                loading = false,
                error = yearsResult.exceptionOrNull()?.message
                    ?: sectionsResult.exceptionOrNull()?.message
                    ?: loadsResult.exceptionOrNull()?.message
            )
            loadSessions()
        }
    }

    fun selectSource(value: AttendanceSessionSource) {
        if (_state.value.opening || _state.value.scanning || _state.value.closing) return
        _state.value = _state.value.copy(source = value, board = null, error = null, message = null)
    }

    fun selectLoad(loadId: String) {
        _state.value = _state.value.copy(selectedLoadId = loadId, board = null, error = null)
    }

    fun selectSection(sectionId: String) {
        _state.value = _state.value.copy(selectedSectionId = sectionId, board = null, error = null)
    }

    fun changeDate(delta: Int) {
        if (delta == 0 || _state.value.loading || _state.value.opening || _state.value.scanning || _state.value.closing) return
        _state.value = _state.value.copy(date = shiftManilaDate(_state.value.date, delta), board = null, scanLog = null, error = null, message = null)
        loadSessions()
    }

    fun updateStartsAt(value: String) {
        _state.value = _state.value.copy(startsAt = value.filter { it.isDigit() || it == ':' }.take(5))
    }

    fun updateEndsAt(value: String) {
        _state.value = _state.value.copy(endsAt = value.filter { it.isDigit() || it == ':' }.take(5))
    }

    fun updateGraceMinutes(value: String) {
        _state.value = _state.value.copy(graceMinutes = value.filter(Char::isDigit).take(3))
    }

    fun updateScannerValue(value: String) {
        _state.value = _state.value.copy(scannerValue = value.take(80))
    }

    fun selectScanKind(value: String) {
        if (value in setOf("IN", "OUT")) _state.value = _state.value.copy(scanKind = value)
    }

    fun loadSessions() {
        val repository = attendanceRepository ?: return
        if (!canAccess()) return
        val date = _state.value.date
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            repository.listSessions(date).fold(
                onSuccess = { result ->
                    _state.value = _state.value.copy(
                        loading = false,
                        sessions = result.sessions,
                        error = null
                    )
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(loading = false, error = error.message ?: "Unable to load attendance sessions.")
                }
            )
        }
    }

    fun openSession() {
        if (!canWrite()) {
            _state.value = _state.value.copy(error = "Your account cannot open attendance sessions.")
            return
        }
        val current = _state.value
        val grace = current.graceMinutes.toIntOrNull()
        if (grace == null || grace !in 0..240) {
            _state.value = current.copy(error = "Grace minutes must be between 0 and 240.")
            return
        }
        val request = when (current.source) {
            AttendanceSessionSource.CLASS_LOAD -> {
                val id = current.selectedLoadId ?: run {
                    _state.value = current.copy(error = "Choose an assigned class before opening a session.")
                    return
                }
                AttendanceOpenSessionRequestDto(loadId = id, date = current.date, graceMinutes = grace)
            }
            AttendanceSessionSource.HOMEROOM_SECTION -> {
                val id = current.selectedSectionId ?: run {
                    _state.value = current.copy(error = "Choose a section before opening a homeroom session.")
                    return
                }
                if (!isValidTime(current.startsAt) || !isValidTime(current.endsAt) || current.startsAt >= current.endsAt) {
                    _state.value = current.copy(error = "Homeroom sessions need valid start and end times (HH:mm).")
                    return
                }
                AttendanceOpenSessionRequestDto(
                    sectionId = id,
                    date = current.date,
                    graceMinutes = grace,
                    startsAt = current.startsAt,
                    endsAt = current.endsAt
                )
            }
        }
        val repository = attendanceRepository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(opening = true, error = null, message = null)
            repository.openSession(request).fold(
                onSuccess = { board ->
                    _state.value = _state.value.copy(
                        opening = false,
                        board = board,
                        message = "Attendance session opened for ${board.session.sectionName}.",
                        error = null,
                        scannerValue = ""
                    )
                    loadSessions()
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(opening = false, error = error.message ?: "Unable to open this attendance session.")
                }
            )
        }
    }

    fun openBoard(sessionId: String) {
        val repository = attendanceRepository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, message = null, scanLog = null)
            repository.sessionBoard(sessionId).fold(
                onSuccess = { board ->
                    _state.value = _state.value.copy(loading = false, board = board, scannerValue = "", error = null)
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(loading = false, error = error.message ?: "Unable to load the session board.")
                }
            )
        }
    }

    fun scan() {
        if (!canWrite()) {
            _state.value = _state.value.copy(error = "Your account cannot scan attendance IDs.")
            return
        }
        val current = _state.value
        val board = current.board ?: return
        if (board.session.status != "OPEN") {
            _state.value = current.copy(error = "This attendance session is closed.")
            return
        }
        if (current.scannerValue.isBlank()) {
            _state.value = current.copy(error = "Enter or scan a learner LRN before submitting.")
            return
        }
        val repository = attendanceRepository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(scanning = true, error = null, message = null, scanApplied = null)
            repository.scanSession(board.session.id, current.scannerValue.trim(), current.scanKind).fold(
                onSuccess = { result ->
                    _state.value = _state.value.copy(
                        scanning = false,
                        scannerValue = "",
                        scanApplied = result.applied,
                        message = result.message.ifBlank { if (result.applied) "Attendance scan accepted." else "Attendance scan rejected." },
                        error = if (result.applied) null else result.message.ifBlank { "The scan was not applied." }
                    )
                    refreshBoard()
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(scanning = false, error = error.message ?: "Unable to submit this scan.")
                }
            )
        }
    }

    fun closeSession() {
        if (!canWrite()) {
            _state.value = _state.value.copy(error = "Your role cannot close attendance sessions.")
            return
        }
        val board = _state.value.board ?: return
        if (board.session.status != "OPEN") return
        val repository = attendanceRepository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(closing = true, error = null, message = null)
            repository.closeSession(board.session.id).fold(
                onSuccess = { closed ->
                    _state.value = _state.value.copy(
                        closing = false,
                        board = closed,
                        message = "Session closed. Further scans are no longer accepted.",
                        error = null
                    )
                    loadSessions()
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(closing = false, error = error.message ?: "The session could not be closed.")
                }
            )
        }
    }

    fun loadScanLog() {
        val board = _state.value.board ?: return
        val repository = attendanceRepository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            repository.scanLog(sessionId = board.session.id, limit = 200).fold(
                onSuccess = { log -> _state.value = _state.value.copy(loading = false, scanLog = log) },
                onFailure = { error -> _state.value = _state.value.copy(loading = false, error = error.message ?: "Unable to load the scan ledger.") }
            )
        }
    }

    fun refreshBoard() {
        val id = _state.value.board?.session?.id ?: return
        val repository = attendanceRepository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)
            repository.sessionBoard(id).fold(
                onSuccess = { board ->
                    _state.value = _state.value.copy(loading = false, board = board)
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(loading = false, error = error.message ?: "Unable to refresh the session board.")
                }
            )
        }
    }
}

private fun isValidTime(value: String): Boolean {
    val match = Regex("^(?:[01]?\\d|2[0-3]):[0-5]\\d$").matches(value)
    return match
}

private fun todayManilaDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    .apply { timeZone = TimeZone.getTimeZone("Asia/Manila") }
    .format(Date())

private fun shiftManilaDate(value: String, delta: Int): String {
    val zone = TimeZone.getTimeZone("Asia/Manila")
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = zone; isLenient = false }
    val parsed = runCatching { format.parse(value) }.getOrNull() ?: return todayManilaDate()
    val cal = Calendar.getInstance(zone, Locale.US).apply { time = parsed; add(Calendar.DAY_OF_MONTH, delta) }
    return format.format(cal.time)
}
