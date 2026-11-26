package ph.edu.sfc.connect.data.remote.student

data class StudentProfileDto(val student: StudentIdentityDto? = null)
data class StudentIdentityDto(
    val id: String = "", val lrn: String? = null, val firstName: String = "",
    val lastName: String = "", val campus: StudentCampusDto? = null,
    val enrollment: StudentEnrollmentDto? = null
)
data class StudentCampusDto(val id: String = "", val name: String = "")
data class StudentEnrollmentDto(
    val id: String = "", val status: String = "", val section: StudentSectionDto? = null,
    val academicYear: StudentAcademicYearDto? = null
)
data class StudentSectionDto(
    val name: String = "", val gradeLevel: String = "", val levelType: String = "", val program: String? = null
)
data class StudentAcademicYearDto(val id: String = "", val code: String = "")

data class StudentScheduleDto(
    val term: StudentTermDto? = null, val section: StudentScheduleSectionDto? = null,
    val rows: List<StudentScheduleRowDto> = emptyList()
)
data class StudentTermDto(val id: String = "", val code: String = "", val type: String = "")
data class StudentScheduleSectionDto(val name: String = "", val gradeLevel: String = "")
data class StudentScheduleRowDto(
    val id: String = "", val code: String = "", val subject: String = "",
    val facultyName: String? = null, val schedule: List<StudentScheduleEntryDto> = emptyList()
)
data class StudentScheduleEntryDto(val day: String = "", val start: String = "", val end: String = "", val room: String? = null)

data class StudentGradesDto(val terms: List<StudentGradeTermDto> = emptyList())
data class StudentGradeTermDto(
    val id: String = "", val code: String = "", val type: String = "",
    val academicYearCode: String = "", val startsAt: String = "", val endsAt: String = "",
    val subjects: List<StudentGradeSubjectDto> = emptyList(), val gwa: Double? = null
)
data class StudentGradeSubjectDto(
    val subjectId: String = "", val code: String = "", val name: String = "", val units: Double? = null,
    val levelType: String = "", val components: List<StudentGradeComponentDto> = emptyList(), val final: Double? = null
)
data class StudentGradeComponentDto(
    val component: String = "", val rawScore: Double? = null, val baseScore: Double? = null,
    val transmuted: Double? = null, val remarks: String? = null
)

data class StudentAttendanceDto(val summary: StudentAttendanceSummaryDto? = null, val recent: List<StudentAttendanceRecordDto> = emptyList())
data class StudentAttendanceSummaryDto(
    val PRESENT: Int = 0, val LATE: Int = 0, val ABSENT: Int = 0, val EXCUSED: Int = 0,
    val total: Int = 0, val rate: Double? = null, val month: String = ""
)
data class StudentAttendanceRecordDto(
    val id: String = "", val date: String = "", val subjectCode: String? = null,
    val subjectName: String? = null, val status: String = "", val note: String? = null
)

data class StudentFinanceDto(
    val assessmentTotal: Double = 0.0,
    val paid: Double = 0.0,
    val balance: Double = 0.0,
    val assessments: List<StudentAssessmentDto> = emptyList(),
    val payments: List<StudentPaymentDto> = emptyList()
)
data class StudentAssessmentDto(
    val id: String = "",
    val academicYear: StudentFinanceAcademicYearDto? = null,
    val total: Double = 0.0,
    val paid: Double = 0.0,
    val balance: Double = 0.0,
    val items: List<StudentAssessmentItemDto> = emptyList()
)
data class StudentFinanceAcademicYearDto(val id: String = "", val code: String = "")
data class StudentAssessmentItemDto(val id: String = "", val name: String = "", val amount: Double = 0.0)
data class StudentPaymentDto(
    val id: String = "",
    val orNumber: String = "",
    val amount: Double = 0.0,
    val method: String = "",
    val status: String = "",
    val reference: String? = null,
    val note: String? = null,
    val paidAt: String = ""
)
