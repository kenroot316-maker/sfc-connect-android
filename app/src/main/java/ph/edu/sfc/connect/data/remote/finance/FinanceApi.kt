package ph.edu.sfc.connect.data.remote.finance

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.POST
import retrofit2.http.Query

/** Authenticated finance contracts. Server RBAC, RLS and audit remain authoritative. */
interface FinanceApi {
    @GET("v1/finance/overview")
    suspend fun overview(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Query("day") day: String? = null): Response<FinanceOverviewDto>

    @GET("v1/finance/students/{studentId}/statement")
    suspend fun studentStatement(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Path("studentId") studentId: String): Response<StudentStatementDto>

    @GET("v1/finance/reports/collections")
    suspend fun collections(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Query("day") day: String? = null, @Query("orFrom") orFrom: String? = null, @Query("orTo") orTo: String? = null): Response<CollectionsReportDto>

    @GET("v1/finance/reports/aging")
    suspend fun aging(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String): Response<AgingReportDto>

    @GET("v1/students")
    suspend fun financeStudents(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Query("q") query: String? = null): Response<List<FinanceStudentDto>>

    @GET("v1/finance/fee-items")
    suspend fun feeItems(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Query("active") active: Boolean? = null): Response<List<FinanceFeeItemDto>>

    @POST("v1/finance/fee-items")
    suspend fun createFeeItem(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Body body: FinanceFeeItemWriteDto): Response<FinanceFeeItemDto>

    @PATCH("v1/finance/fee-items/{id}")
    suspend fun updateFeeItem(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Path("id") id: String, @Body body: FinanceFeeItemWriteDto): Response<FinanceFeeItemDto>

    @GET("v1/finance/academic-years")
    suspend fun academicYears(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String): Response<FinanceAcademicYearsDto>

    @GET("v1/finance/sections")
    suspend fun financeSections(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Query("academicYearId") academicYearId: String): Response<List<FinanceSectionDto>>

    @POST("v1/finance/assessments")
    suspend fun createAssessment(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Body body: FinanceCreateAssessmentWriteDto): Response<FinanceAssessmentCreatedDto>

    @GET("v1/finance/assessments/bulk-preview")
    suspend fun previewBulkAssessment(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("scope") scope: String,
        @Query("sectionId") sectionId: String?,
        @Query("gradeLevel") gradeLevel: String?,
        @Query("academicYearId") academicYearId: String
    ): Response<FinanceBulkAssessmentPreviewDto>

    @POST("v1/finance/assessments/bulk")
    suspend fun createBulkAssessments(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Body body: FinanceBulkAssessmentWriteDto): Response<FinanceBulkAssessmentResultDto>

    @GET("v1/finance/assessments")
    suspend fun assessments(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Query("studentId") studentId: String): Response<List<FinanceAdminAssessmentDto>>

    @GET("v1/finance/payments")
    suspend fun payments(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Query("status") status: String? = null): Response<List<FinanceAdminPaymentDto>>

    @POST("v1/finance/payments")
    suspend fun recordPayment(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Body body: FinanceRecordPaymentWriteDto): Response<FinanceRecordedPaymentDto>

    // Student/Parent mock-gateway routes; identity and environment are enforced by the backend.
    @POST("v1/portal/me/payments")
    suspend fun createPortalDemoPayment(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Body body: FinancePortalPaymentWriteDto): Response<FinancePortalPaymentDto>

    @POST("v1/portal/me/payments/{id}/confirm")
    suspend fun confirmPortalDemoPayment(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Path("id") id: String): Response<FinancePortalPaymentDto>

    @POST("v1/finance/payments/{id}/confirm")
    suspend fun confirmPayment(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Path("id") id: String): Response<FinanceMutationResultDto>

    @POST("v1/finance/payments/{id}/refund")
    suspend fun refundPayment(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Path("id") id: String, @Body body: FinanceNoteWriteDto): Response<FinanceMutationResultDto>

    @POST("v1/finance/payments/{id}/void")
    suspend fun voidPayment(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Path("id") id: String, @Body body: FinanceReasonWriteDto): Response<FinanceMutationResultDto>
}
