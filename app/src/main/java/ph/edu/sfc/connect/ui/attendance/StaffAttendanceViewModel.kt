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
import ph.edu.sfc.connect.data.remote.attendance.StaffAttendanceDayDto
import ph.edu.sfc.connect.data.remote.attendance.StaffAttendanceMonthDto
import ph.edu.sfc.connect.domain.repository.StaffAttendanceRepository
import ph.edu.sfc.connect.data.repository.canReadStaffAttendanceDayRole
import ph.edu.sfc.connect.data.repository.canReadStaffAttendanceWorkspaceRole
import ph.edu.sfc.connect.data.repository.canScanStaffAttendanceRole

enum class StaffAttendanceTab { MY_RECORD, CAMPUS_OVERVIEW }

data class StaffAttendanceUiState(
    val tab: StaffAttendanceTab = StaffAttendanceTab.MY_RECORD,
    val month: String = currentManilaMonth(),
    val date: String = currentManilaDate(),
    val monthRecord: StaffAttendanceMonthDto? = null,
    val dayOverview: StaffAttendanceDayDto? = null,
    val loading: Boolean = false,
    val scanning: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val lastScanApplied: Boolean? = null
)

class StaffAttendanceViewModel(
    private val repository: StaffAttendanceRepository?,
    private val role: String
) : ViewModel() {
    private val _state = MutableStateFlow(StaffAttendanceUiState())
    val state: StateFlow<StaffAttendanceUiState> = _state.asStateFlow()

    fun canReadWorkspace(): Boolean = canReadStaffAttendanceWorkspaceRole(role)
    fun canReadCampusOverview(): Boolean = canReadStaffAttendanceDayRole(role)
    fun canScanSelf(): Boolean = canScanStaffAttendanceRole(role)

    fun refresh() {
        if (!canReadWorkspace()) {
            _state.value = _state.value.copy(error = "Staff attendance is available to signed-in school staff accounts.")
            return
        }
        loadCurrentTab()
    }

    fun selectTab(tab: StaffAttendanceTab) {
        if (tab == StaffAttendanceTab.CAMPUS_OVERVIEW && !canReadCampusOverview()) return
        _state.value = _state.value.copy(tab = tab, error = null, message = null)
        loadCurrentTab()
    }

    fun changeMonth(delta: Int) {
        if (delta == 0 || _state.value.loading || _state.value.scanning) return
        val next = shiftManilaMonth(_state.value.month, delta)
        _state.value = _state.value.copy(month = next, monthRecord = null, error = null, message = null)
        if (_state.value.tab == StaffAttendanceTab.MY_RECORD) loadCurrentTab()
    }

    fun changeDate(delta: Int) {
        if (delta == 0 || _state.value.loading || _state.value.scanning) return
        val next = shiftManilaDate(_state.value.date, delta)
        _state.value = _state.value.copy(date = next, dayOverview = null, error = null, message = null)
        if (_state.value.tab == StaffAttendanceTab.CAMPUS_OVERVIEW) loadCurrentTab()
    }

    fun scan(kind: String) {
        if (!canScanSelf()) {
            _state.value = _state.value.copy(error = "Your account cannot use the staff attendance scanner.")
            return
        }
        if (kind !in setOf("IN", "OUT")) return
        val source = repository ?: run {
            _state.value = _state.value.copy(error = "Staff attendance is not connected to this school API.")
            return
        }
        if (_state.value.scanning || _state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(scanning = true, error = null, message = null, lastScanApplied = null)
            val result = source.scan(kind)
            result.fold(
                onSuccess = { reply ->
                    _state.value = _state.value.copy(
                        scanning = false,
                        message = reply.message.ifBlank {
                            if (reply.applied) "Staff attendance recorded." else "The scan was not applied."
                        },
                        error = if (reply.applied) null else reply.message.ifBlank { "The scan was not accepted." },
                        lastScanApplied = reply.applied
                    )
                    if (reply.applied) loadCurrentTab()
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(
                        scanning = false,
                        error = error.message ?: "Staff attendance could not be recorded."
                    )
                }
            )
        }
    }

    fun suggestedScanKind(): String? {
        if (!canScanSelf()) return null
        if (_state.value.month != currentManilaMonth()) return null
        val today = currentManilaDate()
        val record = _state.value.monthRecord?.rows?.firstOrNull { it.date == today }
        return when {
            record?.timeIn.isNullOrBlank() -> "IN"
            record?.timeOut.isNullOrBlank() -> "OUT"
            else -> null
        }
    }

    private fun loadCurrentTab() {
        val source = repository ?: run {
            _state.value = _state.value.copy(loading = false, error = "Staff attendance is not connected to this school API.")
            return
        }
        val current = _state.value
        if (current.tab == StaffAttendanceTab.CAMPUS_OVERVIEW) {
            if (!canReadCampusOverview()) {
                _state.value = _state.value.copy(loading = false, error = "Campus-wide staff attendance is restricted to authorized campus leadership roles.")
                return
            }
            viewModelScope.launch {
                _state.value = _state.value.copy(loading = true, error = null)
                source.staffDay(current.date).fold(
                    onSuccess = { report ->
                        _state.value = _state.value.copy(loading = false, dayOverview = report, error = null)
                    },
                    onFailure = { error ->
                        _state.value = _state.value.copy(loading = false, error = error.message ?: "Unable to load the staff attendance overview.")
                    }
                )
            }
        } else {
            viewModelScope.launch {
                _state.value = _state.value.copy(loading = true, error = null)
                source.myMonth(current.month).fold(
                    onSuccess = { report ->
                        _state.value = _state.value.copy(loading = false, monthRecord = report, error = null)
                    },
                    onFailure = { error ->
                        _state.value = _state.value.copy(loading = false, error = error.message ?: "Unable to load your attendance record.")
                    }
                )
            }
        }
    }
}

private fun currentManilaMonth(): String = SimpleDateFormat("yyyy-MM", Locale.US)
    .apply { timeZone = TimeZone.getTimeZone("Asia/Manila") }
    .format(Date())

private fun currentManilaDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    .apply { timeZone = TimeZone.getTimeZone("Asia/Manila") }
    .format(Date())

private fun shiftManilaMonth(value: String, delta: Int): String {
    val zone = TimeZone.getTimeZone("Asia/Manila")
    val parser = SimpleDateFormat("yyyy-MM", Locale.US).apply {
        timeZone = zone
        isLenient = false
    }
    val date = runCatching { parser.parse(value) }.getOrNull() ?: return currentManilaMonth()
    val calendar = Calendar.getInstance(zone, Locale.US).apply { time = date; add(Calendar.MONTH, delta) }
    return SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = zone }.format(calendar.time)
}

private fun shiftManilaDate(value: String, delta: Int): String {
    val zone = TimeZone.getTimeZone("Asia/Manila")
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = zone
        isLenient = false
    }
    val date = runCatching { parser.parse(value) }.getOrNull() ?: return currentManilaDate()
    val calendar = Calendar.getInstance(zone, Locale.US).apply { time = date; add(Calendar.DAY_OF_MONTH, delta) }
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = zone }.format(calendar.time)
}
