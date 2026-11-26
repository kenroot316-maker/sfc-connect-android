package ph.edu.sfc.connect.domain.model

data class AdmissionWindowAdmin(
    val id: String,
    val name: String,
    val status: String,
    val opensAt: String,
    val closesAt: String,
    val levelTypes: List<String>,
    val academicYearCode: String?,
    val blurb: String?,
    val submissionCap: Int?,
    val submissions: Int,
    val privacyNoticeVersion: String?,
    val documentsDeleteAfterDays: Int,
    val campusCode: String?
)

data class AdmissionApplicationSummary(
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
)

data class AdmissionApplicationPage(
    val total: Int,
    val items: List<AdmissionApplicationSummary>
)

data class AdmissionRequirementAdmin(
    val id: String,
    val code: String,
    val label: String,
    val description: String?,
    val mode: String,
    val required: Boolean,
    val levelTypes: List<String>,
    val applicantTypes: List<String>,
    val guidance: String?,
    val order: Int
)

data class AdmissionAdminDocument(
    val id: String,
    val code: String,
    val label: String,
    val mode: String,
    val required: Boolean,
    val status: String,
    val deferredUntil: String?,
    val reviewerNote: String?,
    val filename: String?,
    val byteSize: Long?,
    val documentUrl: String?,
    val isOverdue: Boolean
)

data class AdmissionAdminEvent(
    val id: String,
    val kind: String,
    val at: String,
    val label: String,
    val actorName: String?,
    val note: String?
)

data class AdmissionApplicationDetail(
    val id: String,
    val applicationNo: String,
    val status: String,
    val applicantType: String,
    val levelType: String,
    val gradeLevel: String,
    val program: String?,
    val track: String?,
    val department: String?,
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
    val windowName: String,
    val documents: List<AdmissionAdminDocument>,
    val events: List<AdmissionAdminEvent>
)


data class AdmissionDecisionOutcome(
    val status: String,
    val provisionedStudentId: String?,
    val provisionedStudentName: String?
)

data class AdmissionDocumentStatusChange(
    val requirementCode: String,
    val status: String,
    val previousStatus: String
)

data class AdmissionCampusCodeRotation(val admissionCode: String)


data class AdmissionRequirementDraft(
    val code: String,
    val label: String,
    val description: String?,
    val mode: String,
    val required: Boolean,
    val levelTypes: List<String>,
    val applicantTypes: List<String>,
    val guidance: String?,
    val order: Int
)

data class AdmissionRequirementChanges(
    val label: String? = null,
    val description: String? = null,
    val mode: String? = null,
    val required: Boolean? = null,
    val levelTypes: List<String>? = null,
    val applicantTypes: List<String>? = null,
    val guidance: String? = null,
    val order: Int? = null
)
