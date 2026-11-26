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
