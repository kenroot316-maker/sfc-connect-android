package ph.edu.sfc.connect.data.remote.admissions

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

/** Read-only registrar desk transport; backend RBAC/tenant middleware is authoritative. */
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

    @GET("v1/admissions/windows/{windowId}/requirements")
    suspend fun requirements(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("windowId") windowId: String
    ): Response<List<AdmissionRequirementAdminDto>>
}
