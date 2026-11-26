package ph.edu.sfc.connect.data.remote.attendance

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.Query

interface AttendanceApi {
    @GET("v1/attendance/roster")
    suspend fun roster(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("loadId") loadId: String,
        @Query("date") date: String
    ): Response<AttendanceRosterDto>

    @GET("v1/attendance/sessions")
    suspend fun listSessions(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("date") date: String,
        @Query("sectionId") sectionId: String? = null,
        @Query("loadId") loadId: String? = null
    ): Response<AttendanceSessionListDto>

    @POST("v1/attendance/sessions")
    suspend fun openSession(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Body body: AttendanceOpenSessionRequestDto
    ): Response<AttendanceSessionBoardDto>

    @GET("v1/attendance/sessions/{id}")
    suspend fun sessionBoard(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") sessionId: String
    ): Response<AttendanceSessionBoardDto>

    @PATCH("v1/attendance/sessions/{id}/close")
    suspend fun closeSession(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") sessionId: String
    ): Response<AttendanceSessionBoardDto>

    @POST("v1/attendance/scan")
    suspend fun scanSession(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Body body: AttendanceSessionScanRequestDto
    ): Response<AttendanceSessionScanResponseDto>

    @GET("v1/attendance/scan-log")
    suspend fun scanLog(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("sessionId") sessionId: String? = null,
        @Query("limit") limit: Int = 100
    ): Response<AttendanceScanLogDto>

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
