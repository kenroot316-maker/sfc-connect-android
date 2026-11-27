package ph.edu.sfc.connect.data.remote.parent

import ph.edu.sfc.connect.data.remote.student.*

data class ParentChildrenDto(val children: List<ParentChildSummaryDto> = emptyList())
data class ParentChildSummaryDto(
    val id: String = "", val firstName: String = "", val lastName: String = "",
    val lrn: String? = null, val relationship: String = "",
    val section: String? = null, val gradeLevel: String? = null,
    val levelType: String? = null, val program: String? = null,
    val academicYearCode: String? = null,
    val assessmentTotal: Double = 0.0, val paid: Double = 0.0, val balance: Double = 0.0,
    val attendanceRate: Double? = null, val gwa: Double? = null
)

data class ParentChildDetailDto(
    val student: StudentIdentityDto? = null,
    val grades: StudentGradesDto? = null,
    val attendance: StudentAttendanceDto? = null,
    val finance: ParentFinanceDto? = null
)
data class ParentFinanceDto(
    val assessmentTotal: Double = 0.0, val paid: Double = 0.0, val balance: Double = 0.0,
    val assessments: List<ParentAssessmentDto> = emptyList(),
    val payments: List<ParentPaymentDto> = emptyList()
)
data class ParentAssessmentDto(
    val id: String = "", val academicYear: ParentAcademicYearDto? = null,
    val total: Double = 0.0, val paid: Double = 0.0, val balance: Double = 0.0,
    val items: List<ParentAssessmentItemDto> = emptyList()
)
data class ParentAcademicYearDto(val id: String = "", val code: String = "")
data class ParentAssessmentItemDto(val id: String = "", val name: String = "", val amount: Double = 0.0)
data class ParentPortalPaymentWriteDto(
    val assessmentId: String,
    val amount: Double,
    val method: String
)

data class ParentPaymentDto(
    val id: String = "", val orNumber: String = "", val amount: Double = 0.0,
    val method: String = "", val status: String = "", val reference: String? = null,
    val note: String? = null, val paidAt: String = ""
)
