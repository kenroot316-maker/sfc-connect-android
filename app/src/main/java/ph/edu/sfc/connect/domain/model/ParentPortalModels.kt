package ph.edu.sfc.connect.domain.model

data class ParentChildSummary(
    val id: String, val firstName: String, val lastName: String,
    val relationship: String, val section: String?, val gradeLevel: String?,
    val levelType: String?, val academicYearCode: String?,
    val assessmentTotal: Double, val paid: Double, val balance: Double,
    val attendanceRate: Double?, val gwa: Double?
) {
    val fullName: String get() = listOf(firstName, lastName).filter(String::isNotBlank).joinToString(" ")
}
data class ParentChildDetail(
    val profile: StudentPortalData,
    val grades: StudentGradesData,
    val attendance: StudentAttendanceData,
    val finance: ParentFinanceData,
    val schedule: StudentScheduleData = StudentScheduleData(null, null, emptyList())
)
data class ParentFinanceData(
    val assessmentTotal: Double, val paid: Double, val balance: Double,
    val assessments: List<ParentAssessment>, val payments: List<ParentPayment>
)
data class ParentAssessment(
    val academicYearCode: String?, val total: Double, val paid: Double, val balance: Double,
    val items: List<ParentAssessmentItem>
)
data class ParentAssessmentItem(val name: String, val amount: Double)
data class ParentPayment(
    val orNumber: String, val amount: Double, val method: String,
    val status: String, val paidAt: String,
    val id: String? = null, val reference: String? = null, val note: String? = null
)
