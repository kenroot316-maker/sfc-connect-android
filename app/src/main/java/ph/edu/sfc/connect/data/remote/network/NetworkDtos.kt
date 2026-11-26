package ph.edu.sfc.connect.data.remote.network

data class NetworkSummaryDto(
    val generatedAt: String,
    val campuses: List<CampusMetricsDto> = emptyList(),
    val totals: CampusMetricsDto
)

data class CampusMetricsDto(
    val id: String,
    val name: String,
    val slug: String,
    val levelTypes: List<String> = emptyList(),
    val academicYear: NetworkAcademicYearDto?,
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

data class NetworkAcademicYearDto(
    val id: String,
    val code: String
)
