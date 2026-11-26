package ph.edu.sfc.connect.data.remote.faith

data class FaithOverviewDto(
    val upcomingEvents: Int,
    val totalEvents: Int,
    val sacraments: Int,
    val sacramentsByType: List<FaithSacramentCountDto> = emptyList(),
    val pendingServiceLogs: Int,
    val approvedHours: Double
)

data class FaithSacramentCountDto(val type: String, val count: Int)

data class FaithEventDto(
    val id: String,
    val title: String,
    val kind: String,
    val startsAt: String,
    val endsAt: String?,
    val location: String?,
    val description: String?,
    val upcoming: Boolean,
    val attendanceCount: Int
)

data class FaithSacramentDto(
    val id: String,
    val studentId: String,
    val type: String,
    val churchName: String?,
    val date: String?,
    val officiant: String?,
    val notes: String?,
    val student: FaithStudentDto
)

data class FaithServiceLogDto(
    val id: String,
    val studentId: String,
    val date: String,
    val hours: Double,
    val description: String,
    val status: String,
    val reviewNote: String?,
    val student: FaithStudentDto,
    val reviewedBy: FaithReviewerDto?
)

data class FaithStudentDto(
    val id: String,
    val lrn: String?,
    val person: FaithStudentPersonDto
)

data class FaithStudentPersonDto(val firstName: String, val lastName: String)
data class FaithReviewerDto(val name: String?)
