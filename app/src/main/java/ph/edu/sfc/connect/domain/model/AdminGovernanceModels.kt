package ph.edu.sfc.connect.domain.model

data class NetworkSummary(
    val generatedAt: String,
    val campuses: List<CampusMetrics>,
    val totals: CampusMetrics?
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

data class GovernedCampus(
    val id: String,
    val organizationId: String,
    val name: String,
    val slug: String,
    val levelTypes: List<String>,
    val faithFormationEnabled: Boolean,
    val counts: CampusCounts?
)

data class CampusCounts(
    val students: Int,
    val academicYears: Int,
    val sections: Int,
    val users: Int
)

data class AuditEntry(
    val id: String,
    val campusId: String?,
    val actorName: String,
    val action: String,
    val entity: String,
    val entityId: String?,
    val metaJson: String?,
    val createdAt: String
)
