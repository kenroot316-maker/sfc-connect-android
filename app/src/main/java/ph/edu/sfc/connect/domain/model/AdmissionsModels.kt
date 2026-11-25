package ph.edu.sfc.connect.domain.model

data class AdmissionCampus(
    val name: String,
    val code: String,
    val slug: String,
    val intro: String?,
    val levelTypes: List<String>,
    val bannerUrl: String?
)

data class AdmissionWindow(
    val name: String,
    val state: String,
    val opensAt: String,
    val closesAt: String,
    val blurb: String?,
    val levelTypes: List<String>
)

data class AdmissionRequirement(
    val code: String,
    val label: String,
    val description: String?,
    val guidance: String?,
    val mode: String,
    val required: Boolean,
    val order: Int,
    val levelTypes: List<String>,
    val applicantTypes: List<String>
)

data class AdmissionLanding(
    val campus: AdmissionCampus,
    val window: AdmissionWindow?,
    val nextWindowName: String?,
    val nextWindowOpensAt: String?,
    val requirements: List<AdmissionRequirement>
)

data class AdmissionDocument(
    val code: String,
    val label: String,
    val description: String?,
    val guidance: String?,
    val mode: String,
    val required: Boolean,
    val status: String,
    val deferredUntil: String?,
    val reviewerNote: String?,
    val fileName: String?,
    val uploadedAt: String?,
    val byteSize: Long? = null,
    val documentUrl: String? = null,
    val id: String? = null,
    val requirementId: String? = null,
    val receivedAt: String? = null
)

data class ApplicantDraftValues(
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
    val lastGradeCompleted: String = ""
)

data class ApplicantDraft(
    val reference: String,
    val status: String,
    val campusName: String,
    val windowName: String,
    val values: ApplicantDraftValues,
    val documents: List<AdmissionDocument>,
    val submittedAt: String?
)

data class AdmissionStatus(
    val reference: String,
    val status: String,
    val learnerName: String,
    val levelType: String?,
    val gradeLevel: String?,
    val program: String?,
    val submittedAt: String?,
    val decisionNote: String?,
    val campusName: String,
    val documents: List<AdmissionDocument>,
    val nextAction: String
)

enum class ApplicantCredentialKind { DRAFT, TRACKING }

data class ApplicantCredential(
    val reference: String,
    val campusCode: String,
    val secret: String,
    val kind: ApplicantCredentialKind
)
