package ph.edu.sfc.connect.data.remote.excuses

data class ExcuseListDto(
    val items: List<ExcuseLetterDto> = emptyList(),
    val total: Int = 0
)

data class ExcuseSummaryDto(
    val pending: Int = 0,
    val approved: Int = 0,
    val rejected: Int = 0,
    val backfilledCount: Int = 0
)

data class ExcuseLetterDto(
    val id: String = "",
    val campusId: String? = null,
    val studentId: String = "",
    val studentName: String = "",
    val sectionName: String? = null,
    val date: String = "",
    val reason: String = "",
    val status: String = "PENDING",
    val submittedById: String? = null,
    val submittedByName: String? = null,
    val decidedById: String? = null,
    val decidedByName: String? = null,
    val decidedAt: String? = null,
    val decisionNote: String? = null,
    val backfilled: Boolean = false,
    val createdAt: String = "",
    val attendanceUpdated: Int? = null
)

data class CreateExcuseRequestDto(
    val studentId: String,
    val date: String,
    val reason: String
)

data class DecideExcuseRequestDto(
    val status: String,
    val decisionNote: String? = null
)

data class DecideExcuseResultDto(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val date: String = "",
    val reason: String = "",
    val status: String = "",
    val backfilled: Boolean = false,
    val decisionNote: String? = null,
    val attendanceUpdated: Int = 0
)
