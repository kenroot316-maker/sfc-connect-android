package ph.edu.sfc.connect.domain.model

data class ElectionSummary(
    val id: String, val title: String, val description: String?, val status: String,
    val startsAt: String, val endsAt: String, val hasVoted: Boolean, val resultsPublic: Boolean
)
data class ElectionBallot(
    val id: String, val title: String, val status: String, val startsAt: String, val endsAt: String,
    val open: Boolean, val hasVoted: Boolean, val positions: List<ElectionPosition>
)
data class ElectionPosition(
    val id: String, val title: String, val description: String?, val maxSelections: Int,
    val scopeLabel: String?, val candidates: List<ElectionCandidate>
)
data class ElectionCandidate(
    val id: String, val name: String, val party: String?, val slogan: String?, val bio: String?
)
data class ElectionReceipt(val electionId: String, val code: String, val sequence: Int, val castDay: String, val note: String)
data class VerifiedElectionBallot(val sequence: Int, val castDay: String, val selections: List<VerifiedElectionSelection>)
data class VerifiedElectionSelection(val position: String, val candidates: List<String>, val abstained: Boolean)
