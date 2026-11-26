package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.*

interface EnrollmentRepository {
    suspend fun directory(query: String? = null, levelType: String? = null, gradeLevel: String? = null, status: String? = null): Result<List<LearnerDirectoryItem>>
    suspend fun enrollments(query: String? = null, levelType: String? = null, status: String? = null, academicYearId: String? = null): Result<List<EnrollmentRecord>>
    suspend fun candidates(query: String? = null, academicYearId: String? = null): Result<List<EnrollmentCandidate>>
    suspend fun profile(studentId: String): Result<LearnerProfile>
    suspend fun createEnrollment(studentId: String, sectionId: String): Result<EnrollmentRecord>
    suspend fun batchEnroll(studentIds: List<String>, sectionId: String): Result<BatchEnrollmentResult>
    suspend fun updateEnrollment(enrollmentId: String, status: String? = null, sectionId: String? = null, note: String? = null): Result<EnrollmentRecord>
    suspend fun sf1(sectionId: String): Result<Sf1Report>
    suspend fun sf1Csv(sectionId: String): Result<String>
}
