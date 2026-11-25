package ph.edu.sfc.connect.data.remote.elections

import com.google.gson.JsonObject
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

interface ElectionAdminApi {
    @GET("v1/elections/admin")
    suspend fun list(@Header("Authorization") bearer: String, @Header("x-tenant-id") campusId: String): Response<List<ElectionAdminSummaryDto>>

    @GET("v1/elections/{id}/admin")
    suspend fun detail(@Header("Authorization") bearer: String, @Header("x-tenant-id") campusId: String, @Path("id") id: String): Response<JsonObject>

    @GET("v1/elections/{id}/roll")
    suspend fun roll(@Header("Authorization") bearer: String, @Header("x-tenant-id") campusId: String, @Path("id") id: String): Response<JsonObject>

    @GET("v1/elections/{id}/audit")
    suspend fun audit(@Header("Authorization") bearer: String, @Header("x-tenant-id") campusId: String, @Path("id") id: String): Response<JsonObject>

    @GET("v1/elections/{id}/live")
    suspend fun live(@Header("Authorization") bearer: String, @Header("x-tenant-id") campusId: String, @Path("id") id: String): Response<JsonObject>

    @POST("v1/elections/{id}/open")
    suspend fun open(@Header("Authorization") bearer: String, @Header("x-tenant-id") campusId: String, @Path("id") id: String): Response<JsonObject>

    @POST("v1/elections/{id}/close")
    suspend fun close(@Header("Authorization") bearer: String, @Header("x-tenant-id") campusId: String, @Path("id") id: String): Response<JsonObject>

    @POST("v1/elections/{id}/publish")
    suspend fun publish(@Header("Authorization") bearer: String, @Header("x-tenant-id") campusId: String, @Path("id") id: String): Response<JsonObject>

    @POST("v1/elections/{id}/cancel")
    suspend fun cancel(@Header("Authorization") bearer: String, @Header("x-tenant-id") campusId: String, @Path("id") id: String): Response<JsonObject>
}

data class ElectionAdminSummaryDto(
    val id: String = "", val title: String = "", val kind: String = "", val status: String = "",
    val startsAt: String = "", val endsAt: String = "", val resultsVisibility: String = "",
    val positions: Int = 0, val candidates: Int = 0, val eligible: Int = 0,
    val voted: Int = 0, val ballotsCast: Int = 0, val createdAt: String = ""
)
