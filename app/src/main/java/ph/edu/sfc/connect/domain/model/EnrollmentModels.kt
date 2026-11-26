package ph.edu.sfc.connect.domain.model

data class LearnerDirectoryItem(
    val id: String, val lrn: String?, val status: String,
    val firstName: String, val lastName: String, val middleName: String?,
    val sex: String?, val enrollmentId: String?, val enrollmentStatus: String?,
    val levelType: String?, val gradeLevel: String?, val sectionName: String?,
    val program: String?, val academicYearCode: String?
) { val displayName: String get() = listOfNotNull(lastName, firstName, middleName).joinToString(", ").trimEnd(',', ' ') }

data class LearnerProfile(
    val id: String, val lrn: String?, val status: String,
    val displayName: String, val sex: String?, val birthDate: String?,
    val email: String?, val phone: String?, val address: String?,
    val campusName: String?, val current: String?,
    val guardians: List<LearnerGuardian>, val history: List<LearnerHistory>,
    val attendance: String?, val grades: String?, val finance: String?
)
data class LearnerGuardian(val name: String, val relationship: String?, val phone: String?, val email: String?, val occupation: String?)
data class LearnerHistory(val year: String, val section: String, val level: String, val status: String, val adviser: String?)
data class EnrollmentRecord(
    val id: String, val status: String, val studentId: String, val learnerName: String,
    val lrn: String?, val sectionId: String, val sectionName: String,
    val gradeLevel: String, val levelType: String, val academicYear: String
)
data class EnrollmentCandidate(val id: String, val lrn: String?, val name: String, val sex: String?)
data class Sf1Report(
    val schoolName: String, val sectionName: String, val gradeLevel: String,
    val levelType: String, val adviserName: String?, val academicYear: String,
    val capacity: Int, val rows: List<Sf1LearnerRow>, val male: Int,
    val female: Int, val total: Int
)
data class Sf1LearnerRow(
    val number: Int, val lrn: String?, val name: String, val sex: String?,
    val birthDate: String?, val age: Int?, val address: String?,
    val guardian: String?, val guardianRelationship: String?, val guardianContact: String?
)

data class BatchEnrollmentResult(
    val sectionName: String,
    val createdCount: Int,
    val skipped: List<String>
)
