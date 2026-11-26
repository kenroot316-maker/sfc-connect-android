package ph.edu.sfc.connect.domain.model

data class StudentPortalData(
    val firstName: String, val lastName: String, val lrn: String?, val campusName: String?,
    val sectionName: String?, val gradeLevel: String?, val levelType: String?, val academicYearCode: String?,
    val studentId: String? = null
)
data class StudentScheduleData(
    val termCode: String?, val sectionName: String?, val rows: List<StudentScheduleClass>
)
data class StudentScheduleClass(
    val code: String, val subject: String, val facultyName: String?, val entries: List<StudentScheduleEntry>
)
data class StudentScheduleEntry(val day: String, val start: String, val end: String, val room: String?)
data class StudentGradesData(val terms: List<StudentGradeTerm>)
data class StudentGradeTerm(
    val id: String, val code: String, val type: String, val academicYearCode: String,
    val subjects: List<StudentGradeSubject>, val gwa: Double?
)
data class StudentGradeSubject(val code: String, val name: String, val units: Double?, val final: Double?)
data class StudentAttendanceData(
    val month: String, val present: Int, val late: Int, val absent: Int, val excused: Int,
    val total: Int, val rate: Double?, val recent: List<StudentAttendanceRecord>
)
data class StudentAttendanceRecord(
    val date: String, val subject: String?, val status: String, val note: String?
)
data class StudentFinanceData(
    val assessmentTotal: Double,
    val paid: Double,
    val balance: Double,
    val assessments: List<StudentFinanceAssessment>,
    val payments: List<StudentFinancePayment>
)
data class StudentFinanceAssessment(
    val id: String,
    val academicYearCode: String,
    val total: Double,
    val paid: Double,
    val balance: Double,
    val items: List<StudentFinanceItem>
)
data class StudentFinanceItem(val name: String, val amount: Double)
data class StudentFinancePayment(
    val orNumber: String,
    val amount: Double,
    val method: String,
    val status: String,
    val reference: String?,
    val note: String?,
    val paidAt: String
)
