package ph.edu.sfc.connect.data.remote.grading

import com.google.gson.annotations.SerializedName

data class GradeSheetDto(
    val scope: GradeScopeDto? = null,
    val locked: Boolean = false,
    val lockedAt: String? = null,
    val lockedByName: String? = null,
    val review: GradeReviewDto? = null,
    val reviewState: String? = null,
    val weights: GradeWeightsDto? = null,
    val rows: List<GradeRowDto> = emptyList(),
    val summary: GradeSummaryDto? = null
)
data class GradeScopeDto(
    val loadId: String? = null,
    val sectionId: String? = null,
    val sectionName: String? = null,
    val gradeLevel: String? = null,
    val levelType: String? = null,
    val program: String? = null,
    val subjectId: String? = null,
    val subjectCode: String? = null,
    val subjectName: String? = null,
    val termId: String? = null,
    val termCode: String? = null,
    val termType: String? = null,
    val termStartsAt: String? = null,
    val termEndsAt: String? = null,
    val isBasicEd: Boolean = false,
    val weightGroup: String? = null,
    val facultyName: String? = null,
    val adviserName: String? = null
)
data class GradeCellDto(
    val id: String? = null,
    val raw: Double? = null,
    val base: Double? = null,
    val percent: Double? = null,
    val updatedAt: String? = null
)
data class GradeFinalCellDto(
    val id: String? = null,
    val raw: Double? = null,
    val base: Double? = null,
    val percent: Double? = null,
    val transmuted: Double? = null,
    val remarks: String? = null,
    val updatedAt: String? = null
)
data class GradeRowDto(
    val no: Int = 0,
    val enrollmentId: String,
    val studentId: String? = null,
    val lrn: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val middleName: String? = null,
    val name: String? = null,
    val sex: String? = null,
    val components: Map<String, GradeCellDto?> = emptyMap(),
    @SerializedName("final") val finalGrade: GradeFinalCellDto? = null,
    val parts: Map<String, Double?> = emptyMap(),
    val initial: Double? = null,
    val transmuted: Double? = null,
    val remarks: String? = null,
    val descriptor: String? = null,
    val passed: Boolean? = null,
    val incomplete: List<String> = emptyList()
)
data class GradeReviewDto(
    val status: String? = null,
    val finalizedByName: String? = null,
    val finalizedAt: String? = null,
    val reviewedByName: String? = null,
    val reviewedAt: String? = null
)
data class GradeWeightsDto(val WW: Int = 0, val PT: Int = 0, val QA: Int = 0)
data class GradeSummaryDto(
    val total: Int = 0,
    val complete: Int = 0,
    val incomplete: Int = 0,
    val passing: Int = 0,
    val failing: Int = 0,
    val average: Double? = null,
    val highest: Double? = null,
    val lowest: Double? = null
)
data class GradeLoadRequestDto(val loadId: String)
data class SaveScoresRequestDto(val loadId: String, val entries: List<GradeScoreEntryDto>)
data class GradeScoreEntryDto(
    val enrollmentId: String,
    val component: String,
    val rawScore: Double?,
    val baseScore: Double
)
data class SaveScoresResultDto(
    val scope: GradeScopeDto? = null,
    val saved: Int = 0,
    val cleared: Int = 0,
    val submitted: Int = 0,
    val filledBefore: Int = 0
)
