package ph.edu.sfc.connect.domain.model

data class FaithFormationOverview(
    val upcomingEvents: Int,
    val totalEvents: Int,
    val sacraments: Int,
    val sacramentsByType: List<FaithSacramentCount>,
    val pendingServiceLogs: Int,
    val approvedHours: Double
)

data class FaithSacramentCount(val type: String, val count: Int)

data class FaithFormationEvent(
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
