package ph.edu.sfc.connect.data.remote.grading

import com.google.gson.JsonObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

interface GradingApi {
    @GET("v1/grading/sheet")
    suspend fun sheet(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("loadId") loadId: String
    ): Response<GradeSheetDto>

    @POST("v1/grading/scores")
    suspend fun saveScores(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Body body: SaveScoresRequestDto
    ): Response<SaveScoresResultDto>

    @POST("v1/grading/finalize")
    suspend fun finalizeGrades(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Body body: GradeLoadRequestDto
    ): Response<JsonObject>
}
