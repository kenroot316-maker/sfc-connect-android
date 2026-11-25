package ph.edu.sfc.connect.data.remote.elections

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

interface ElectionsApi {
    @GET("v1/elections/mine")
    suspend fun mine(@Header("Authorization") bearer: String, @Header("x-tenant-id") campusId: String): Response<List<ElectionSummaryDto>>

    @GET("v1/elections/{id}/ballot")
    suspend fun ballot(@Header("Authorization") bearer: String, @Header("x-tenant-id") campusId: String, @Path("id") electionId: String): Response<ElectionBallotDto>

    @POST("v1/elections/{id}/vote")
    suspend fun cast(@Header("Authorization") bearer: String, @Header("x-tenant-id") campusId: String, @Path("id") electionId: String, @Body body: CastBallotRequest): Response<CastBallotResponse>

    @POST("v1/elections/{id}/verify")
    suspend fun verify(@Header("Authorization") bearer: String, @Header("x-tenant-id") campusId: String, @Path("id") electionId: String, @Body body: VerifyBallotRequest): Response<VerifyBallotResponse>
}
