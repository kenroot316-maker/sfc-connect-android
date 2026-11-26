package ph.edu.sfc.connect.data.remote.admissions

import ph.edu.sfc.connect.domain.model.AdmissionAdminDocument
import ph.edu.sfc.connect.domain.model.AdmissionAdminEvent
import ph.edu.sfc.connect.domain.model.AdmissionApplicationDetail
import ph.edu.sfc.connect.domain.model.AdmissionApplicationPage
import ph.edu.sfc.connect.domain.model.AdmissionApplicationSummary
import ph.edu.sfc.connect.domain.model.AdmissionRequirementAdmin
import ph.edu.sfc.connect.domain.model.AdmissionWindowAdmin

data class AdmissionWindowAdminDto(
    val id: String,
    val name: String,
    val status: String,
    val opensAt: String,
    val closesAt: String,
    val levelTypes: List<String>,
    val academicYearId: String?,
    val academicYearCode: String?,
    val blurb: String?,
    val submissionCap: Int?,
    val submissions: Int,
    val privacyNoticeVersion: String?,
    val documentsDeleteAfterDays: Int,
    val campusCode: String?
) {
    fun toDomain() = AdmissionWindowAdmin(
        id, name, status, opensAt, closesAt, levelTypes, academicYearCode,
        blurb, submissionCap, submissions, privacyNoticeVersion,
        documentsDeleteAfterDays, campusCode
    )
}

data class AdmissionApplicationPageDto(
    val total: Int,
    val items: List<AdmissionApplicationSummaryDto>
) {
    fun toDomain() = AdmissionApplicationPage(total, items.map { it.toDomain() })
}

data class AdmissionApplicationSummaryDto(
    val id: String,
    val applicationNo: String,
    val firstName: String,
    val lastName: String,
    val levelType: String,
    val gradeLevel: String,
    val program: String?,
    val applicantType: String,
    val status: String,
    val submittedAt: String,
    val docsReceived: Int,
    val docsTotal: Int
) {
    fun toDomain() = AdmissionApplicationSummary(
        id, applicationNo, firstName, lastName, levelType, gradeLevel, program,
        applicantType, status, submittedAt, docsReceived, docsTotal
    )
}

data class AdmissionRequirementAdminDto(
    val id: String,
    val windowId: String,
    val code: String,
    val label: String,
    val description: String?,
    val mode: String,
    val required: Boolean,
    val levelTypes: List<String>,
    val applicantTypes: List<String>,
    val guidance: String?,
    val order: Int
) {
    fun toDomain() = AdmissionRequirementAdmin(
        id, code, label, description, mode, required, levelTypes,
        applicantTypes, guidance, order
    )
}

data class AdmissionApplicationDetailDto(
    val id: String,
    val applicationNo: String,
    val status: String,
    val applicantType: String,
    val levelType: String,
    val gradeLevel: String,
    val program: String?,
    val track: String?,
    val alternateProgram: String?,
    val department: String?,
    val priorStrand: String?,
    val schoolYear: String?,
    val firstName: String,
    val middleName: String?,
    val lastName: String,
    val lrn: String?,
    val sex: String?,
    val birthDate: String?,
    val birthPlace: String?,
    val nationality: String?,
    val religion: String?,
    val addressStreet: String?,
    val addressBarangay: String?,
    val addressCity: String?,
    val addressProvince: String?,
    val guardianName: String?,
    val guardianRelation: String?,
    val guardianPhone: String?,
    val guardianEmail: String?,
    val previousSchool: String?,
    val previousSchoolAddress: String?,
    val lastGradeCompleted: String?,
    val submittedAt: String?,
    val reviewedAt: String?,
    val decisionReason: String?,
    val decisionNote: String?,
    val reviewedByName: String?,
    val provisionedStudentId: String?,
    val window: AdmissionWindowDetailDto,
    val documents: List<AdmissionAdminDocumentDto>,
    val events: List<AdmissionAdminEventDto>
) {
    fun toDomain() = AdmissionApplicationDetail(
        id, applicationNo, status, applicantType, levelType, gradeLevel, program,
        track, department, schoolYear, firstName, middleName, lastName, lrn, sex,
        birthDate, birthPlace, nationality, religion, addressStreet, addressBarangay,
        addressCity, addressProvince, guardianName, guardianRelation, guardianPhone,
        guardianEmail, previousSchool, previousSchoolAddress, lastGradeCompleted,
        submittedAt, reviewedAt, decisionReason, decisionNote, reviewedByName,
        provisionedStudentId, window.name, documents.map { it.toDomain() },
        events.map { it.toDomain() }
    )
}

data class AdmissionWindowDetailDto(
    val id: String,
    val name: String,
    val academicYearCode: String?
)

data class AdmissionAdminDocumentDto(
    val id: String,
    val code: String,
    val label: String,
    val description: String?,
    val mode: String,
    val required: Boolean,
    val guidance: String?,
    val order: Int,
    val status: String,
    val deferredUntil: String?,
    val reviewerNote: String?,
    val filename: String?,
    val byteSize: Long?,
    val documentUrl: String?,
    val requirementId: String,
    val receivedAt: String?,
    val isOverdue: Boolean
) {
    fun toDomain() = AdmissionAdminDocument(
        id, code, label, mode, required, status, deferredUntil,
        reviewerNote, filename, byteSize, documentUrl, isOverdue
    )
}

data class AdmissionAdminEventDto(
    val id: String,
    val kind: String,
    val at: String,
    val label: String,
    val actorName: String?,
    val note: String?
) {
    fun toDomain() = AdmissionAdminEvent(id, kind, at, label, actorName, note)
}


data class AdmissionDecisionRequestDto(
    val action: String,
    val reason: String? = null,
    val note: String? = null,
    val requirementCodes: List<String>? = null,
    val dueAt: String? = null
)

data class AdmissionReopenRequestDto(val reason: String)

data class AdmissionDecisionResultDto(
    val status: String,
    val provisionedStudentId: String? = null,
    val student: AdmissionProvisionedStudentDto? = null
)

data class AdmissionProvisionedStudentDto(
    val id: String? = null,
    val lrn: String? = null,
    val name: String? = null
)

data class AdmissionReopenResultDto(val status: String)

data class AdmissionCampusCodeRotationDto(
    val admissionCode: String,
    val campus: AdmissionRotatedCampusDto
)

data class AdmissionRotatedCampusDto(
    val id: String,
    val admissionCode: String
)

data class AdmissionCreateRequirementRequestDto(
    val code: String,
    val label: String,
    val description: String? = null,
    val mode: String,
    val required: Boolean = true,
    val levelTypes: List<String> = emptyList(),
    val applicantTypes: List<String> = emptyList(),
    val guidance: String? = null,
    val order: Int = 0
)

data class AdmissionUpdateRequirementRequestDto(
    val label: String? = null,
    val description: String? = null,
    val mode: String? = null,
    val required: Boolean? = null,
    val levelTypes: List<String>? = null,
    val applicantTypes: List<String>? = null,
    val guidance: String? = null,
    val order: Int? = null
)

data class AdmissionDeleteRequirementResultDto(val ok: Boolean)

data class AdmissionDocumentStatusRequestDto(
    val status: String,
    val note: String? = null
)

data class AdmissionDocumentStatusResultDto(
    val id: String,
    val requirementCode: String,
    val status: String,
    val previousStatus: String
)


fun AdmissionDecisionResultDto.toDomain() = ph.edu.sfc.connect.domain.model.AdmissionDecisionOutcome(
    status = status,
    provisionedStudentId = provisionedStudentId,
    provisionedStudentName = student?.name
)

fun AdmissionDocumentStatusResultDto.toDomain() = ph.edu.sfc.connect.domain.model.AdmissionDocumentStatusChange(
    requirementCode = requirementCode,
    status = status,
    previousStatus = previousStatus
)

fun AdmissionCampusCodeRotationDto.toDomain() = ph.edu.sfc.connect.domain.model.AdmissionCampusCodeRotation(
    admissionCode = admissionCode
)
