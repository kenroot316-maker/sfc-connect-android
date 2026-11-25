package ph.edu.sfc.connect.data.remote.admissions

import ph.edu.sfc.connect.domain.model.AdmissionCampus
import ph.edu.sfc.connect.domain.model.AdmissionDocument
import ph.edu.sfc.connect.domain.model.AdmissionLanding
import ph.edu.sfc.connect.domain.model.AdmissionRequirement
import ph.edu.sfc.connect.domain.model.AdmissionStatus
import ph.edu.sfc.connect.domain.model.AdmissionWindow
import ph.edu.sfc.connect.domain.model.ApplicantDraft
import ph.edu.sfc.connect.domain.model.ApplicantDraftValues

data class AdmissionLandingDto(
    val campus: AdmissionCampusDto,
    val window: AdmissionWindowDto?,
    val nextWindow: AdmissionNextWindowDto?,
    val requirements: List<AdmissionRequirementDto> = emptyList()
) {
    fun toDomain() = AdmissionLanding(
        campus = campus.toDomain(),
        window = window?.toDomain(),
        nextWindowName = nextWindow?.name,
        nextWindowOpensAt = nextWindow?.opensAt,
        requirements = requirements.map { it.toDomain() }
    )
}

data class AdmissionCampusDto(
    val name: String,
    val code: String,
    val slug: String,
    val intro: String?,
    val levelTypes: List<String>,
    val bannerUrl: String?
) {
    fun toDomain() = AdmissionCampus(name, code, slug, intro, levelTypes, bannerUrl)
}

data class AdmissionWindowDto(
    val id: String,
    val name: String,
    val state: String,
    val opensAt: String,
    val closesAt: String,
    val blurb: String?,
    val bannerUrl: String?,
    val levelTypes: List<String>,
    val privacyNoticeVersion: String?,
    val documentsDeleteAfterDays: Int?
) {
    fun toDomain() = AdmissionWindow(name, state, opensAt, closesAt, blurb, levelTypes)
}

data class AdmissionNextWindowDto(val name: String, val opensAt: String)

data class AdmissionRequirementDto(
    val code: String,
    val label: String,
    val description: String?,
    val guidance: String?,
    val mode: String,
    val required: Boolean,
    val order: Int,
    val levelTypes: List<String>,
    val applicantTypes: List<String>
) {
    fun toDomain() = AdmissionRequirement(
        code, label, description, guidance, mode, required, order, levelTypes, applicantTypes
    )
}

data class CreateApplicantDraftRequest(val campusCode: String)
data class CreateApplicantDraftResponse(
    val reference: String,
    val draftToken: String,
    val status: String
)

data class PatchApplicantDraftRequest(val values: ApplicantDraftValuesDto)
data class SubmitApplicantDraftRequest(val consentName: String, val consentVersion: String? = null)
data class SubmitApplicantDraftResponse(
    val reference: String,
    val applicationNo: String,
    val trackingCode: String?,
    val status: String,
    val learnerName: String?
)
data class ApplicantStatusLookupRequest(val reference: String, val code: String)
data class ApplicantStatusLookupResponse(val reference: String)

data class ApplicantDraftViewDto(
    val reference: String,
    val status: String,
    val campus: AdmissionApplicantCampusDto,
    val window: AdmissionApplicantWindowDto,
    val values: ApplicantDraftValuesDto,
    val documents: List<AdmissionDraftDocumentDto> = emptyList(),
    val submittedAt: String?
) {
    fun toDomain() = ApplicantDraft(
        reference = reference,
        status = status,
        campusName = campus.name,
        windowName = window.name,
        values = values.toDomain(),
        documents = documents.map { it.toDomain() },
        submittedAt = submittedAt
    )
}

data class AdmissionApplicantCampusDto(val name: String, val code: String)
data class AdmissionApplicantWindowDto(
    val name: String,
    val opensAt: String,
    val closesAt: String,
    val privacyNoticeVersion: String?,
    val documentsDeleteAfterDays: Int?
)

/** Mirrors ApplicationDataDto and draftPayload.values in the NestJS API. */
data class ApplicantDraftValuesDto(
    val applicantType: String = "",
    val levelType: String = "",
    val gradeLevel: String = "",
    val program: String = "",
    val track: String = "",
    val alternateProgram: String = "",
    val department: String = "",
    val priorStrand: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val middleName: String = "",
    val sex: String = "",
    val birthDate: String = "",
    val birthPlace: String = "",
    val nationality: String = "",
    val religion: String = "",
    val lrn: String = "",
    val addressStreet: String = "",
    val addressBarangay: String = "",
    val addressCity: String = "",
    val addressProvince: String = "",
    val guardianName: String = "",
    val guardianRelation: String = "",
    val guardianPhone: String = "",
    val guardianEmail: String = "",
    val previousSchool: String = "",
    val previousSchoolAddress: String = "",
    val lastGradeCompleted: String = "",
    val consentName: String = ""
) {
    fun toDomain() = ApplicantDraftValues(
        applicantType, levelType, gradeLevel, program, track, alternateProgram, department,
        priorStrand, firstName, lastName, middleName, sex, birthDate, birthPlace,
        nationality, religion, lrn, addressStreet, addressBarangay, addressCity,
        addressProvince, guardianName, guardianRelation, guardianPhone, guardianEmail,
        previousSchool, previousSchoolAddress, lastGradeCompleted
    )
}

data class AdmissionDraftDocumentDto(
    val code: String,
    val label: String,
    val description: String?,
    val guidance: String?,
    val mode: String,
    val required: Boolean,
    val status: String,
    val reviewerNote: String?,
    val deferredUntil: String?,
    val fileName: String?,
    val uploadedAt: String?
) {
    fun toDomain() = AdmissionDocument(
        code = code,
        label = label,
        description = description,
        guidance = guidance,
        mode = mode,
        required = required,
        status = status,
        deferredUntil = deferredUntil,
        reviewerNote = reviewerNote,
        fileName = fileName,
        uploadedAt = uploadedAt
    )
}

data class AdmissionStatusDocumentDto(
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
    val id: String?,
    val requirementId: String,
    val receivedAt: String?
) {
    fun toDomain() = AdmissionDocument(
        code = code,
        label = label,
        description = description,
        guidance = guidance,
        mode = mode,
        required = required,
        status = status,
        deferredUntil = deferredUntil,
        reviewerNote = reviewerNote,
        fileName = filename,
        uploadedAt = receivedAt,
        byteSize = byteSize,
        documentUrl = documentUrl,
        id = id,
        requirementId = requirementId,
        receivedAt = receivedAt
    )
}

data class ApplicantStatusDto(
    val reference: String,
    val applicationNo: String,
    val status: String,
    val levelType: String?,
    val gradeLevel: String?,
    val program: String?,
    val track: String?,
    val applicantType: String?,
    val learner: ApplicantLearnerDto,
    val submittedAt: String?,
    val decisionNote: String?,
    val campus: AdmissionApplicantCampusDto,
    val documentsDeleteAfter: String?,
    val documents: List<AdmissionStatusDocumentDto> = emptyList(),
    val nextAction: String,
    val exam: Any?
) {
    fun toDomain() = AdmissionStatus(
        reference = reference,
        status = status,
        learnerName = learner.fullName,
        levelType = levelType,
        gradeLevel = gradeLevel,
        program = program,
        submittedAt = submittedAt,
        decisionNote = decisionNote,
        campusName = campus.name,
        documents = documents.map { it.toDomain() },
        nextAction = nextAction
    )
}

data class ApplicantLearnerDto(
    val fullName: String,
    val levelType: String?,
    val gradeLevel: String?,
    val program: String?,
    val applicantType: String?
)

data class ApplicantDocumentEnvelopeDto(val document: AdmissionDraftDocumentDto)
