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
