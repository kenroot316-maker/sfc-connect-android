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
    val rollSealedAt: String?, val openedAt: String?, val closedAt: String?, val publishedAt: String?
)
data class ElectionRollOverview(
    val sealed: Boolean, val total: Int, val voted: Int, val withoutLogin: Int,
    val byRole: Map<String, Int>, val byLevel: Map<String, Int>
)
data class ElectionAuditOverview(
    val status: String, val ballotsCast: Int, val ballotsStored: Int, val agrees: Boolean,
    val votedMarked: Int, val eligibleWithoutLogin: Int, val eligible: Int,
    val recipe: String, val ballotHasVoterColumn: Boolean
)
