package ph.edu.sfc.connect.data.remote.attendance

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

interface AttendanceApi {
    @GET("v1/attendance/roster")
    suspend fun roster(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("loadId") loadId: String,
        @Query("date") date: String
    ): Response<AttendanceRosterDto>

    @GET("v1/attendance/staff/me")
    suspend fun staffMonth(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("month") month: String
    ): Response<StaffAttendanceMonthDto>

    @GET("v1/attendance/staff")
    suspend fun staffDay(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("date") date: String
    ): Response<StaffAttendanceDayDto>

    @POST("v1/attendance/staff/scan")
    suspend fun staffScan(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Body body: StaffAttendanceScanRequestDto
    ): Response<StaffAttendanceScanResponseDto>

    @POST("v1/attendance/mark")
    suspend fun mark(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Body body: MarkAttendanceRequestDto
    ): Response<AttendanceSaveResultDto>
}
