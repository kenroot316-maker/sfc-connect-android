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
    val description: String = "", val kind: String = "SSG",
    val positionItems: List<ElectionAdminPosition> = emptyList(), val officers: List<ElectionAdminOfficer> = emptyList()
)
data class ElectionAdminPosition(
    val id: String, val title: String, val scope: String, val maxSelections: Int,
    val candidates: List<ElectionAdminCandidate>, val description: String = "",
    val levelType: String? = null, val gradeLevel: String? = null, val program: String? = null,
    val order: Int = 0
)
data class ElectionAdminCandidate(
    val id: String, val displayName: String, val status: String, val party: String?,
    val slogan: String = "", val bio: String = "", val order: Int = 0
)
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

data class ElectionCandidateResult(
    val candidateId: String, val displayName: String, val party: String?,
    val status: String, val votes: Int, val percent: Double, val rank: Int
)
data class ElectionPositionResult(
    val positionId: String, val title: String, val ballotsWithChoice: Int,
    val abstentions: Int, val candidates: List<ElectionCandidateResult>
)
data class ElectionResultsOverview(
    val ballotsCounted: Int, val ballotsCast: Int, val chainMismatch: Boolean,
    val positions: List<ElectionPositionResult>
)
data class ElectionTurnoutOverview(
    val eligible: Int, val voted: Int, val percent: Double,
    val recentVotes: Int, val windowMinutes: Int, val ratePerMinute: Double,
    val byRole: Map<String, String>, val byLevel: Map<String, String>
)
data class ElectionChainOverview(
    val chainValid: Boolean, val matchesSealedHead: Boolean?, val sealedHead: String?,
    val verified: Boolean, val totalBallots: Int, val recipe: String,
    val brokenAtSeq: Int?, val reason: String?
)
data class ElectionReportingOverview(
    val turnout: ElectionTurnoutOverview,
    val results: ElectionResultsOverview?,
    val chain: ElectionChainOverview
)
