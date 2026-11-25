package ph.edu.sfc.connect.domain.model

data class ElectionAdminSummary(
    val id: String, val title: String, val kind: String, val status: String,
    val startsAt: String, val endsAt: String, val resultsVisibility: String,
    val positions: Int, val candidates: Int, val eligible: Int, val voted: Int, val ballotsCast: Int
)
data class ElectionAdminOverview(
    val id: String, val title: String, val status: String, val startsAt: String, val endsAt: String,
    val resultsVisibility: String, val positions: Int, val candidates: Int,
    val eligible: Int, val voted: Int, val ballotsCast: Int,
    val rollSealedAt: String?, val openedAt: String?, val closedAt: String?, val publishedAt: String?,
    val eligibilityRoles: List<String> = emptyList(), val eligibleLevels: List<String> = emptyList(),
    val eligibleGrades: List<String> = emptyList(), val eligiblePrograms: List<String> = emptyList(),
    val positionItems: List<ElectionAdminPosition> = emptyList(), val officers: List<ElectionAdminOfficer> = emptyList()
)
data class ElectionAdminPosition(val id: String, val title: String, val scope: String, val maxSelections: Int, val candidates: List<ElectionAdminCandidate>)
data class ElectionAdminCandidate(val id: String, val displayName: String, val status: String, val party: String?)
data class ElectionAdminOfficer(val id: String, val userId: String, val name: String, val email: String, val role: String)
data class ElectionRollOverview(
    val sealed: Boolean, val total: Int, val voted: Int, val withoutLogin: Int,
    val byRole: Map<String, Int>, val byLevel: Map<String, Int>
)
data class ElectionAuditOverview(
    val status: String, val ballotsCast: Int, val ballotsStored: Int, val agrees: Boolean,
    val votedMarked: Int, val eligibleWithoutLogin: Int, val eligible: Int,
    val recipe: String, val ballotHasVoterColumn: Boolean
)
