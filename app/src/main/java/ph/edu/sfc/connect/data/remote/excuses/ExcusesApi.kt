package ph.edu.sfc.connect.data.remote.excuses

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ExcusesApi {
    @GET("v1/excuses")
    suspend fun list(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("status") status: String? = null,
        @Query("limit") limit: Int = 100
    ): Response<ExcuseListDto>

    @GET("v1/excuses/summary")
    suspend fun summary(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<ExcuseSummaryDto>

    @GET("v1/excuses/mine")
    suspend fun mine(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<ExcuseListDto>

    @POST("v1/excuses")
    suspend fun submit(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Body body: CreateExcuseRequestDto
    ): Response<ExcuseLetterDto>

    @POST("v1/excuses/{id}/decide")
    suspend fun decide(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") letterId: String,
        @Body body: DecideExcuseRequestDto
    ): Response<DecideExcuseResultDto>
}
