package ph.edu.sfc.connect.data.remote.admissions

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.PATCH
import retrofit2.http.DELETE
import retrofit2.http.Query

/** Authenticated admissions desk transport; server RBAC, audit, and tenant middleware are authoritative. */
interface AdmissionsAdminApi {
    @GET("v1/admissions/windows")
    suspend fun windows(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<List<AdmissionWindowAdminDto>>

    @GET("v1/admissions/applications")
    suspend fun applications(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("status") status: String? = null,
        @Query("levelType") levelType: String? = null,
        @Query("applicantType") applicantType: String? = null,
        @Query("documents") documents: String? = null,
        @Query("q") query: String? = null,
        @Query("take") take: Int = 50,
        @Query("skip") skip: Int = 0
    ): Response<AdmissionApplicationPageDto>

    @GET("v1/admissions/applications/{id}")
    suspend fun applicationDetail(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") applicationId: String
    ): Response<AdmissionApplicationDetailDto>

    @POST("v1/admissions/applications/{id}/decision")
    suspend fun decide(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") applicationId: String,
        @Body body: AdmissionDecisionRequestDto
    ): Response<AdmissionDecisionResultDto>

    @POST("v1/admissions/applications/{id}/reopen")
    suspend fun reopen(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") applicationId: String,
        @Body body: AdmissionReopenRequestDto
    ): Response<AdmissionReopenResultDto>

    @POST("v1/admissions/campus-code/rotate")
    suspend fun rotateCampusCode(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<AdmissionCampusCodeRotationDto>

    @POST("v1/admissions/windows/{windowId}/requirements")
    suspend fun createRequirement(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("windowId") windowId: String,
        @Body body: AdmissionCreateRequirementRequestDto
    ): Response<AdmissionRequirementAdminDto>

    @PATCH("v1/admissions/requirements/{id}")
    suspend fun updateRequirement(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") requirementId: String,
        @Body body: AdmissionUpdateRequirementRequestDto
    ): Response<AdmissionRequirementAdminDto>

    @DELETE("v1/admissions/requirements/{id}")
    suspend fun deleteRequirement(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") requirementId: String
    ): Response<AdmissionDeleteRequirementResultDto>

    @POST("v1/admissions/applications/{id}/documents/{documentId}/status")
    suspend fun setDocumentStatus(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") applicationId: String,
        @Path("documentId") documentId: String,
        @Body body: AdmissionDocumentStatusRequestDto
    ): Response<AdmissionDocumentStatusResultDto>

    @GET("v1/admissions/windows/{windowId}/requirements")
    suspend fun requirements(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("windowId") windowId: String
    ): Response<List<AdmissionRequirementAdminDto>>
}
