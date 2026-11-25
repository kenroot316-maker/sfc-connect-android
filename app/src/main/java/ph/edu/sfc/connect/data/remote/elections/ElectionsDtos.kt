package ph.edu.sfc.connect.data.remote.elections

data class ElectionSummaryDto(
    val id: String = "", val title: String = "", val description: String? = null,
    val kind: String = "", val status: String = "", val startsAt: String = "", val endsAt: String = "",
    val hasVoted: Boolean = false, val votedAt: String? = null, val myRole: String = "",
    val resultsPublic: Boolean = false, val bannerAssetId: String? = null
)
data class ElectionBallotDto(
    val election: BallotElectionDto = BallotElectionDto(), val open: Boolean = false,
    val hasVoted: Boolean = false, val voterRole: String = "", val positions: List<BallotPositionDto> = emptyList()
)
data class BallotElectionDto(val id: String = "", val title: String = "", val status: String = "", val startsAt: String = "", val endsAt: String = "")
data class BallotPositionDto(
    val id: String = "", val title: String = "", val description: String? = null,
    val maxSelections: Int = 1, val scope: String = "", val levelType: String? = null,
    val gradeLevel: String? = null, val program: String? = null,
    val candidates: List<BallotCandidateDto> = emptyList()
)
data class BallotCandidateDto(
    val id: String = "", val displayName: String = "", val party: String? = null,
    val slogan: String? = null, val bio: String? = null, val photoAssetId: String? = null, val order: Int = 0
)
data class CastBallotRequest(val selections: List<BallotSelectionRequest>)
data class BallotSelectionRequest(val positionId: String, val candidateIds: List<String>)
data class CastBallotResponse(val ok: Boolean = false, val seq: Int = 0, val castDay: String = "", val receipt: String = "", val receiptNote: String = "")
data class VerifyBallotRequest(val receipt: String)
data class VerifyBallotResponse(val found: Boolean = false, val seq: Int = 0, val castDay: String = "", val selections: List<VerifiedSelectionDto> = emptyList())
data class VerifiedSelectionDto(val positionId: String = "", val position: String = "", val candidates: List<VerifiedCandidateDto> = emptyList(), val abstained: Boolean = false)
data class VerifiedCandidateDto(val id: String = "", val name: String = "")
