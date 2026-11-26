package ph.edu.sfc.connect.data.remote.attendance

data class AttendanceRosterDto(
    val date: String = "",
    val isToday: Boolean = false,
    val isFuture: Boolean = false,
    val schoolDay: Boolean = false,
    val saved: Boolean = false,
    val savedAt: String? = null,
    val scope: AttendanceScopeDto? = null,
    val rows: List<AttendanceRosterRowDto> = emptyList(),
    val summary: AttendanceSummaryDto? = null
)
data class AttendanceScopeDto(
    val loadId: String? = null,
    val sectionId: String? = null,
    val sectionName: String? = null,
    val subjectCode: String? = null,
    val subjectName: String? = null
)
data class AttendanceRosterRowDto(
    val enrollmentId: String,
    val studentId: String? = null,
    val lrn: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val middleName: String? = null,
    val sex: String? = null,
    val status: String? = null,
    val note: String? = null,
    val recordedAt: String? = null
) {
    val displayName: String
        get() = listOfNotNull(lastName, firstName, middleName).filter(String::isNotBlank).joinToString(", ")
            .ifBlank { "Learner" }
}
data class AttendanceSummaryDto(
    val total: Int = 0,
    val marked: Int = 0,
    val unmarked: Int = 0,
    val present: Int = 0,
    val late: Int = 0,
    val absent: Int = 0,
    val excused: Int = 0,
    val rate: Double? = null
)
data class MarkAttendanceRequestDto(
    val loadId: String,
    val date: String,
    val records: List<AttendanceMarkRowDto>
)
data class AttendanceMarkRowDto(
    val enrollmentId: String,
    val status: String,
    val note: String? = null
)
data class AttendanceSaveResultDto(
    val scope: AttendanceScopeDto? = null,
    val created: Int = 0,
    val updated: Int = 0,
    val tally: Map<String, Int> = emptyMap()
)


/** Authenticated staff self-attendance for the requested Manila calendar month. */
data class StaffAttendanceMonthDto(
    val month: String = "",
    val employeeNo: String? = null,
    val name: String = "",
    val workSchedule: com.google.gson.JsonElement? = null,
    val days: Int = 0,
    val rows: List<StaffAttendanceMonthRowDto> = emptyList(),
    val summary: StaffAttendanceMonthSummaryDto? = null
)

data class StaffAttendanceMonthRowDto(
    val date: String = "",
    val timeIn: String? = null,
    val timeOut: String? = null,
    val minutesLate: Int? = null,
    val status: String? = null,
    val method: String? = null,
    val note: String? = null
)

data class StaffAttendanceMonthSummaryDto(
    val recorded: Int = 0,
    val present: Int = 0,
    val late: Int = 0,
    val absent: Int = 0,
    val excused: Int = 0
)

/** Campus oversight projection. Unrecorded is deliberately not labelled absent. */
data class StaffAttendanceDayDto(
    val date: String = "",
    val isToday: Boolean = false,
    val rows: List<StaffAttendanceDayRowDto> = emptyList(),
    val summary: StaffAttendanceDaySummaryDto? = null
)

data class StaffAttendanceDayRowDto(
    val userId: String = "",
    val name: String = "",
    val role: String = "",
    val employeeNo: String? = null,
    val workSchedule: com.google.gson.JsonElement? = null,
    val recorded: Boolean = false,
    val status: String? = null,
    val timeIn: String? = null,
    val timeOut: String? = null,
    val minutesLate: Int? = null,
    val method: String? = null,
    val note: String? = null
)

data class StaffAttendanceDaySummaryDto(
    val staff: Int = 0,
    val recorded: Int = 0,
    val notIn: Int = 0,
    val present: Int = 0,
    val late: Int = 0,
    val absent: Int = 0,
    val excused: Int = 0
)

data class StaffAttendanceScanRequestDto(
    val kind: String,
    val deviceLabel: String = "SFC Connect Android"
)

data class StaffAttendanceScanResponseDto(
    val result: String = "",
    val applied: Boolean = false,
    val message: String = "",
    val scannedAt: String? = null,
    val kind: String = "",
    val scanId: String? = null,
    val person: StaffAttendanceScanPersonDto? = null,
    val mark: StaffAttendanceScanMarkDto? = null
)

data class StaffAttendanceScanPersonDto(
    val kind: String? = null,
    val name: String? = null,
    val reference: String? = null
)

data class StaffAttendanceScanMarkDto(
    val status: String? = null,
    val minutesLate: Int? = null,
    val timeIn: String? = null,
    val timeOut: String? = null
)
