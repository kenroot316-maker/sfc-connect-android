package ph.edu.sfc.connect.data.remote.tasks

import com.google.gson.annotations.SerializedName

data class StudentTasksDto(
    val student: StudentTaskIdentityDto? = null,
    val toDo: StudentTaskCountsDto? = null,
    val tasks: List<StudentTaskDto> = emptyList()
)
data class StudentTaskIdentityDto(val id: String? = null, val name: String? = null, val sectionName: String? = null)
data class StudentTaskCountsDto(val overdue: Int = 0, val dueSoon: Int = 0, val upcoming: Int = 0, val submitted: Int = 0)
data class StudentTaskDto(
    val id: String, val title: String, val kind: String? = null, val component: String? = null,
    val submissionMode: String? = null, val subjectCode: String? = null, val sectionName: String? = null,
    val termCode: String? = null, val dueAt: String? = null, val closesAt: String? = null,
    val maxScore: Double? = null, val questionCount: Int = 0, val timeLimitMinutes: Int? = null,
    val open: Boolean = false, val status: String? = null, val score: Double? = null,
    val autoScore: Double? = null, val feedback: String? = null, val submittedAt: String? = null,
    val isLate: Boolean = false, val bucket: String? = null
)
data class FacultyTasksDto(val tasks: List<FacultyTaskDto> = emptyList(), val counts: FacultyTaskCountsDto? = null)
data class FacultyTaskCountsDto(
    val total: Int = 0, val draft: Int = 0, val published: Int = 0, val archived: Int = 0,
    val overdue: Int = 0, val awaitingGrading: Int = 0, val missing: Int = 0
)
data class FacultyTaskDto(
    val id: String, val title: String, val kind: String? = null, val status: String? = null,
    val component: String? = null, val submissionMode: String? = null, val loadId: String? = null,
    val subjectCode: String? = null, val subjectName: String? = null, val sectionName: String? = null,
    val gradeLevel: String? = null, val termCode: String? = null, val availableFrom: String? = null,
    val dueAt: String? = null, val closesAt: String? = null, val maxScore: Double? = null,
    val questionCount: Int = 0, val timeLimitMinutes: Int? = null, val enrolled: Int = 0,
    val excused: Int = 0, val missing: Int = 0, val toGrade: Int = 0, val submitted: Int = 0,
    val started: Int = 0, val overdue: Boolean = false
)


/** Learner-safe task detail. The API intentionally omits answer keys and explanations. */
data class StudentTaskDetailDto(
    val task: StudentTaskDetailInfoDto,
    val submission: StudentTaskOpenAttemptDto? = null,
    val timing: StudentTaskTimingDto? = null,
    val excused: Boolean = false,
    val questions: List<StudentTaskQuestionDto> = emptyList()
)

data class StudentTaskDetailInfoDto(
    val id: String,
    val title: String,
    val instructions: String? = null,
    val kind: String? = null,
    val component: String? = null,
    val submissionMode: String? = null,
    val subjectCode: String? = null,
    val subjectName: String? = null,
    val sectionName: String? = null,
    val maxScore: Double? = null,
    val timeLimitMinutes: Int? = null,
    val maxAttempts: Int = 1,
    val allowResubmit: Boolean = false,
    val dueAt: String? = null,
    val closesAt: String? = null,
    val availableFrom: String? = null,
    val rubric: Any? = null
)

data class StudentTaskOpenAttemptDto(
    val id: String,
    val attempt: Int = 1,
    val status: String? = null,
    val startedAt: String? = null,
    val expiresAt: String? = null,
    val textResponse: String? = null,
    val attachmentIds: List<String> = emptyList()
)

data class StudentTaskTimingDto(
    val open: Boolean = false,
    val late: Boolean = false,
    val penaltyPercent: Int = 0,
    val reason: String? = null
)

data class StudentTaskQuestionDto(
    val id: String,
    val order: Int = 0,
    val type: String,
    val prompt: String,
    val points: Double = 1.0,
    val required: Boolean = true,
    val options: List<StudentTaskOptionDto> = emptyList(),
    val tolerance: Double? = null
)

data class StudentTaskOptionDto(
    val id: String,
    val label: String,
    val order: Int? = null
)

data class StudentTaskAnswerInputDto(
    val questionId: String,
    val selectedOptionIds: List<String> = emptyList(),
    val textAnswer: String? = null,
    val numericAnswer: Double? = null,
    val fileAssetIds: List<String> = emptyList()
)

data class StudentTaskWorkRequestDto(
    val answers: List<StudentTaskAnswerInputDto> = emptyList(),
    val textResponse: String? = null,
    val attachmentIds: List<String> = emptyList()
)

data class StudentTaskStartResultDto(
    val submissionId: String,
    val attempt: Int,
    val resumed: Boolean = false
)

data class StudentTaskAutosaveResultDto(
    val saved: Int = 0,
    val at: String? = null
)

data class StudentTaskSubmitResultDto(
    val submissionId: String,
    val status: String,
    val submittedAt: String? = null,
    val late: Boolean = false,
    val penaltyApplied: Int? = null,
    val autoScore: Double? = null,
    val score: Double? = null,
    val pendingManualGrading: Boolean = false,
    val autoSubmitted: Boolean = false,
    val note: String? = null
)

data class StudentTaskSubmissionHistoryDto(
    val task: StudentTaskHistoryInfoDto,
    val attempts: List<StudentTaskAttemptHistoryDto> = emptyList()
)

data class StudentTaskHistoryInfoDto(
    val id: String,
    val title: String,
    val maxScore: Double? = null,
    val kind: String? = null
)

data class StudentTaskAttemptHistoryDto(
    val id: String,
    val attempt: Int = 1,
    val status: String? = null,
    val score: Double? = null,
    val autoScore: Double? = null,
    val maxScore: Double? = null,
    val feedback: String? = null,
    val isLate: Boolean = false,
    val penaltyApplied: Int? = null,
    val submittedAt: String? = null,
    val gradedAt: String? = null,
    val gradedByName: String? = null,
    val textResponse: String? = null,
    val attachmentIds: List<String> = emptyList(),
    val answers: List<StudentTaskAnswerHistoryDto> = emptyList()
)

data class StudentTaskAnswerHistoryDto(
    val questionId: String,
    val selectedOptionIds: List<String> = emptyList(),
    val textAnswer: String? = null,
    val numericAnswer: Double? = null,
    val fileAssetIds: List<String> = emptyList(),
    val awardedPoints: Double? = null,
    val feedback: String? = null
)

/** Server-owned teaching load; only loads assigned to the authenticated caller are returned. */
data class FacultyTaskLoadDto(
    val id: String,
    val subjectCode: String,
    val subjectName: String,
    val sectionName: String,
    val gradeLevel: String? = null,
    val levelType: String? = null,
    val program: String? = null,
    val termCode: String,
    val termType: String? = null,
    val isBasicEd: Boolean = true,
    val taskCount: Int = 0
)

data class CreateFacultyTaskRequestDto(
    val loadId: String,
    val kind: String,
    val title: String,
    val instructions: String? = null,
    val component: String,
    val submissionMode: String,
    val maxScore: Double = 100.0
)

data class FacultyTaskActionResultDto(
    val id: String,
    val status: String? = null,
    val ok: Boolean? = null
)

/** Author-only detail projection. Gson ignores the extra question/rubric fields not needed by this dialog. */
data class FacultyTaskAuthorDetailDto(
    val task: FacultyTaskAuthorInfoDto,
    val canAuthor: Boolean = false
)

data class FacultyTaskAuthorInfoDto(
    val id: String,
    val title: String,
    val instructions: String? = null,
    val kind: String? = null,
    val status: String? = null,
    val component: String? = null,
    val submissionMode: String? = null,
    val loadId: String? = null,
    val maxScore: Double? = null
)

/** Only fields the teacher changed are sent; omitted values remain server-owned. */
data class UpdateFacultyTaskRequestDto(
    val title: String,
    val instructions: String,
    val component: String,
    val submissionMode: String,
    val maxScore: Double? = null
)


/** Teacher/oversight board projection; answer keys and private learner data are not included. */
data class FacultyTaskBoardDto(
    val task: FacultyTaskBoardInfoDto,
    val scope: FacultyTaskBoardScopeDto,
    val counts: FacultyTaskBoardCountsDto,
    val rows: List<FacultyTaskBoardRowDto> = emptyList()
)
data class FacultyTaskBoardInfoDto(
    val id: String,
    val title: String,
    val kind: String? = null,
    val status: String? = null,
    val component: String? = null,
    val submissionMode: String? = null,
    val dueAt: String? = null,
    val closesAt: String? = null,
    val maxScore: Double? = null,
    val allowLate: Boolean = false,
    val latePenaltyPercent: Int? = null,
    val closesHard: Boolean = false
)
data class FacultyTaskBoardScopeDto(
    val loadId: String,
    val sectionName: String,
    val subjectCode: String,
    val termCode: String
)
data class FacultyTaskBoardCountsDto(
    val total: Int = 0,
    val submitted: Int = 0,
    val missing: Int = 0,
    val late: Int = 0,
    val graded: Int = 0,
    val ungraded: Int = 0,
    val excused: Int = 0
)
data class FacultyTaskBoardRowDto(
    val studentId: String,
    val enrollmentId: String,
    val lrn: String? = null,
    val name: String,
    val firstName: String? = null,
    val lastName: String? = null,
    val submissionId: String? = null,
    val attempt: Int? = null,
    val status: String,
    val submitted: Boolean = false,
    val missing: Boolean = false,
    val needsGrading: Boolean = false,
    val isLate: Boolean = false,
    val penaltyApplied: Int? = null,
    val submittedAt: String? = null,
    val score: Double? = null,
    val autoScore: Double? = null,
    val percent: Double? = null,
    val unanswered: Int = 0,
    val excused: Boolean = false,
    val hasOverride: Boolean = false,
    val extendedDueAt: String? = null
)


/** Authorized teacher/oversight grading queue projection. */
data class FacultyTaskGradingQueueDto(
    val task: FacultyTaskGradingTaskDto,
    val questions: List<FacultyTaskGradingQuestionDto> = emptyList(),
    val queued: Int = 0,
    val items: List<FacultyTaskGradingItemDto> = emptyList()
)
data class FacultyTaskGradingTaskDto(
    val id: String,
    val title: String,
    val maxScore: Double,
    val kind: String? = null
)
data class FacultyTaskGradingQuestionDto(
    val id: String,
    val order: Int = 0,
    val type: String,
    val prompt: String,
    val points: Double = 0.0,
    val required: Boolean = false,
    val tolerance: Double? = null,
    val options: List<FacultyTaskGradingOptionDto> = emptyList()
)
data class FacultyTaskGradingOptionDto(
    val id: String,
    val label: String,
    val isCorrect: Boolean = false,
    val order: Int = 0
)
data class FacultyTaskGradingItemDto(
    val submissionId: String,
    val studentId: String,
    val name: String,
    val lrn: String? = null,
    val status: String,
    val attempt: Int = 1,
    val isLate: Boolean = false,
    val penaltyApplied: Int? = null,
    val submittedAt: String? = null,
    val score: Double? = null,
    val autoScore: Double = 0.0,
    val manualPoints: Double = 0.0,
    val textResponse: String? = null,
    val attachmentIds: List<String> = emptyList(),
    val answers: List<FacultyTaskGradingAnswerDto> = emptyList()
)
data class FacultyTaskGradingAnswerDto(
    val questionId: String,
    val selectedOptionIds: List<String> = emptyList(),
    val textAnswer: String? = null,
    val numericAnswer: Double? = null,
    val fileAssetIds: List<String> = emptyList(),
    val awardedPoints: Double? = null,
    val feedback: String? = null
)


/** A teacher's grading submission request. The server remains authoritative for load ownership and score bounds. */
data class GradeTaskAnswerInputDto(
    val questionId: String,
    val awardedPoints: Double,
    val feedback: String? = null
)

/** Per-question marks and an optional overall mark are submitted together. */
data class GradeTaskSubmissionRequestDto(
    val score: Double,
    val feedback: String? = null,
    @SerializedName("return")
    val returnToLearner: Boolean = false,
    val answers: List<GradeTaskAnswerInputDto> = emptyList()
)

/** Result returned after a submission is graded. */
data class GradeTaskSubmissionResultDto(
    val submissionId: String,
    val score: Double?,
    val status: String
)
