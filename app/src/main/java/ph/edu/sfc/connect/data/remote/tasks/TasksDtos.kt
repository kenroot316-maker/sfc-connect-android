package ph.edu.sfc.connect.data.remote.tasks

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
