package ph.edu.sfc.connect.data.remote.faith

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header

/** Read-only Faith Formation contracts. Campus feature-gate and FFC RBAC are enforced by I-LEARN. */
interface FaithApi {
    @GET("v1/faith/overview")
    suspend fun overview(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<FaithOverviewDto>

    @GET("v1/faith/sacraments")
    suspend fun sacraments(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<List<FaithSacramentDto>>

    @GET("v1/faith/service-logs")
    suspend fun serviceLogs(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<List<FaithServiceLogDto>>

    @GET("v1/faith/events")
    suspend fun events(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<List<FaithEventDto>>
}
