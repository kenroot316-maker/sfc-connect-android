package ph.edu.sfc.connect.data.remote.student

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header

/** Student-self-service routes verified in I-LEARN PortalController. */
interface StudentPortalApi {
    @GET("v1/portal/me")
    suspend fun profile(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String): Response<StudentProfileDto>
    @GET("v1/portal/me/schedule")
    suspend fun schedule(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String): Response<StudentScheduleDto>
    @GET("v1/portal/me/grades")
    suspend fun grades(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String): Response<StudentGradesDto>
    @GET("v1/portal/me/attendance")
    suspend fun attendance(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String): Response<StudentAttendanceDto>
    @GET("v1/portal/me/finance")
    suspend fun finance(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String): Response<StudentFinanceDto>
}
