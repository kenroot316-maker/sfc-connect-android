package ph.edu.sfc.connect.domain.model

data class NetworkSummary(
    val generatedAt: String,
    val campuses: List<CampusMetrics>,
    val totals: CampusMetrics
)

data class CampusMetrics(
    val id: String,
    val name: String,
    val slug: String,
    val levelTypes: List<String>,
    val academicYearCode: String?,
    val enrolled: Int,
    val capacity: Int,
    val fillPct: Int,
    val assessedTotal: Double,
    val collectedTotal: Double,
    val collectionRatePct: Int,
    val attendanceMarks: Int,
    val attendanceRatePct: Int?,
    val atRiskCount: Int
)
