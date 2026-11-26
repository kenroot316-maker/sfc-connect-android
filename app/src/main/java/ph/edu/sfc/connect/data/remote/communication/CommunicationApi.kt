package ph.edu.sfc.connect.data.remote.communication

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Read/acknowledge contracts verified against the I-LEARN NestJS controllers.
 * Every call requires the bearer token and campus tenant context explicitly.
 * Do not use these endpoints until an approved non-production API is configured.
 */
interface CommunicationApi {
    @GET("v1/notifications")
    suspend fun notifications(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String?,
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
        @Query("unreadOnly") unreadOnly: String? = null
    ): Response<NotificationListDto>

    @GET("v1/notifications/unread-count")
    suspend fun unreadCount(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<Int>

    @POST("v1/notifications/{id}/read")
    suspend fun markRead(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") notificationId: String
    ): Response<MarkedCountDto>

    @POST("v1/notifications/read-all")
    suspend fun markAllRead(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<MarkedCountDto>

    @GET("v1/announcements")
    suspend fun announcements(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String?,
        @Query("limit") limit: Int = 50
    ): Response<List<AnnouncementDto>>

    @POST("v1/announcements")
    suspend fun createAnnouncement(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String?,
        @Body body: CreateAnnouncementRequestDto
    ): Response<AnnouncementDto>

    @POST("v1/announcements/suspension")
    suspend fun createSuspensionAnnouncement(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String?,
        @Body body: CreateSuspensionAnnouncementRequestDto
    ): Response<AnnouncementDto>
}
