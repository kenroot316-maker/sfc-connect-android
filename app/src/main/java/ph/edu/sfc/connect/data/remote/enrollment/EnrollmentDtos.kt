package ph.edu.sfc.connect.data.remote.enrollment

import com.google.gson.JsonObject

data class EnrollmentDirectoryRowDto(
    val id: String,
    val lrn: String?,
    val status: String,
    val firstName: String,
    val lastName: String,
    val middleName: String?,
    val sex: String?,
    val enrollmentId: String?,
    val enrollmentStatus: String?,
    val levelType: String?,
    val gradeLevel: String?,
    val sectionName: String?,
    val program: String?,
    val academicYearCode: String?
)

data class EnrollmentRecordDto(
    val id: String,
    val status: String,
    val createdAt: String?,
    val student: EnrollmentStudentDto,
    val section: EnrollmentSectionDto,
    val academicYear: EnrollmentYearDto
)

data class EnrollmentStudentDto(
    val id: String, val lrn: String?, val firstName: String,
    val lastName: String, val middleName: String?, val name: String
)
data class EnrollmentSectionDto(
    val id: String, val name: String, val gradeLevel: String,
    val levelType: String, val program: String?
)
data class EnrollmentYearDto(val id: String, val code: String)

data class EnrollmentCandidatesDto(
    val academicYearId: String?,
    val candidates: List<EnrollmentCandidateDto> = emptyList()
)
data class EnrollmentCandidateDto(
    val id: String, val lrn: String?, val firstName: String,
    val lastName: String, val middleName: String?, val sex: String?
)

data class LearnerProfileDto(
    val student: LearnerIdentityDto,
    val current: LearnerCurrentEnrollmentDto?,
    val guardians: List<LearnerGuardianDto> = emptyList(),
    val enrollments: List<LearnerHistoryDto> = emptyList(),
    val attendance: JsonObject? = null,
    val grades: JsonObject? = null,
    val finance: JsonObject? = null
)
data class LearnerIdentityDto(
    val id: String, val lrn: String?, val status: String,
    val firstName: String, val lastName: String, val middleName: String?,
    val sex: String?, val birthDate: String?, val email: String?,
    val phone: String?, val address: String?, val campus: LearnerCampusDto?
)
data class LearnerCampusDto(val id: String, val name: String)
data class LearnerCurrentEnrollmentDto(
    val enrollmentId: String, val status: String, val sectionName: String,
    val gradeLevel: String, val levelType: String, val program: String?,
    val adviserName: String?, val academicYearCode: String
)
data class LearnerGuardianDto(
    val name: String, val relationship: String?, val phone: String?,
    val email: String?, val occupation: String?
)
data class LearnerHistoryDto(
    val id: String, val status: String, val createdAt: String?,
    val academicYear: LearnerHistoryYearDto, val section: LearnerHistorySectionDto
)
data class LearnerHistoryYearDto(val id: String, val code: String, val startsAt: String?, val endsAt: String?)
data class LearnerHistorySectionDto(
    val id: String, val name: String, val gradeLevel: String,
    val levelType: String, val program: String?, val adviserName: String?
)

data class Sf1ReportDto(
    val school: Sf1SchoolDto,
    val section: Sf1SectionDto,
    val academicYear: Sf1YearDto,
    val rows: List<Sf1RowDto> = emptyList(),
    val summary: Sf1SummaryDto
)
data class Sf1SchoolDto(val name: String, val slug: String)
data class Sf1SectionDto(
    val id: String, val name: String, val gradeLevel: String, val levelType: String,
    val program: String?, val track: String?, val adviserName: String?, val capacity: Int
)
data class Sf1YearDto(val code: String, val startsAt: String?, val endsAt: String?)
data class Sf1RowDto(
    val no: Int, val studentId: String, val lrn: String?, val lastName: String,
    val firstName: String, val middleName: String?, val name: String,
    val sex: String?, val birthDate: String?, val age: Int?, val address: String?,
    val guardian: String?, val guardianRelationship: String?, val guardianContact: String?,
    val status: String
)
data class Sf1SummaryDto(val male: Int, val female: Int, val total: Int)

data class CreateEnrollmentRequestDto(
    val studentId: String,
    val sectionId: String
)

data class UpdateEnrollmentRequestDto(
    val status: String? = null,
    val sectionId: String? = null,
    val note: String? = null
)

data class BatchEnrollmentRequestDto(
    val studentIds: List<String>,
    val sectionId: String,
    val overrideCapacity: Boolean = false
)
data class BatchEnrollmentResultDto(
    val section: BatchEnrollmentSectionDto,
    val created: List<BatchEnrollmentCreatedDto> = emptyList(),
    val skipped: List<BatchEnrollmentSkippedDto> = emptyList()
)
data class BatchEnrollmentSectionDto(val id: String, val name: String)
data class BatchEnrollmentCreatedDto(val studentId: String, val enrollmentId: String)
data class BatchEnrollmentSkippedDto(val studentId: String, val reason: String)
