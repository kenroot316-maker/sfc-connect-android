package ph.edu.sfc.connect.data.remote.enrollment

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Body
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

/** Campus-scoped registrar/SIS reads. Server-side tenant and role guards are authoritative. */
interface EnrollmentApi {
    @GET("v1/enrollment/students")
    suspend fun directory(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String,
        @Query("q") query: String? = null,
        @Query("levelType") levelType: String? = null,
        @Query("gradeLevel") gradeLevel: String? = null,
        @Query("status") status: String? = null,
        @Query("limit") limit: Int = 200
    ): Response<List<EnrollmentDirectoryRowDto>>

    @GET("v1/enrollment")
    suspend fun enrollments(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String,
        @Query("academicYearId") academicYearId: String? = null,
        @Query("sectionId") sectionId: String? = null,
        @Query("levelType") levelType: String? = null,
        @Query("status") status: String? = null,
        @Query("q") query: String? = null,
        @Query("limit") limit: Int = 200
    ): Response<List<EnrollmentRecordDto>>

    @GET("v1/enrollment/candidates")
    suspend fun candidates(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String,
        @Query("academicYearId") academicYearId: String? = null,
        @Query("q") query: String? = null,
        @Query("limit") limit: Int = 100
    ): Response<EnrollmentCandidatesDto>

    @GET("v1/enrollment/students/{id}")
    suspend fun profile(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") studentId: String
    ): Response<LearnerProfileDto>

    @POST("v1/enrollment")
    suspend fun createEnrollment(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String,
        @Body body: CreateEnrollmentRequestDto
    ): Response<EnrollmentRecordDto>

    @POST("v1/enrollment/batch")
    suspend fun batchEnroll(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String,
        @Body body: BatchEnrollmentRequestDto
    ): Response<BatchEnrollmentResultDto>

    @PATCH("v1/enrollment/{id}")
    suspend fun updateEnrollment(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") enrollmentId: String,
        @Body body: UpdateEnrollmentRequestDto
    ): Response<EnrollmentRecordDto>

    @GET("v1/enrollment/sf1.csv")
    suspend fun sf1Csv(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String,
        @Query("sectionId") sectionId: String
    ): Response<ResponseBody>

    @GET("v1/enrollment/sf1")
    suspend fun sf1(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String,
        @Query("sectionId") sectionId: String
    ): Response<Sf1ReportDto>
}
