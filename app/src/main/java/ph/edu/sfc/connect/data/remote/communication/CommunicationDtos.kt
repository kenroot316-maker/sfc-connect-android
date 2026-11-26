package ph.edu.sfc.connect.data.remote.communication

import ph.edu.sfc.connect.domain.model.Announcement
import ph.edu.sfc.connect.domain.model.NotificationItem

/** Exact inbox item contract returned by NotificationsService.toView(). */
data class NotificationDto(
    val id: String,
    val campusId: String,
    val userId: String,
    val type: String,
    val title: String,
    val body: String?,
    val link: String?,
    val readAt: String?,
    val createdAt: String
) {
    fun toDomain() = NotificationItem(
        id = id,
        type = type,
        title = title,
        body = body,
        link = link,
        readAt = readAt,
        createdAt = createdAt
    )
}

data class NotificationListDto(
    val items: List<NotificationDto>,
    val total: Int,
    val unreadCount: Int
)

data class MarkedCountDto(val marked: Int)

/** Fixed GET /v1/announcements contract documented by the backend controller. */
data class AnnouncementDto(
    val id: String,
    val title: String,
    val body: String,
    val audience: List<String>,
    val pinned: Boolean,
    val publishedAt: String,
    val authorName: String,
    val scope: String,
    val suspensionDate: String? = null
) {
    fun toDomain() = Announcement(
        id = id,
        title = title,
        body = body,
        audience = audience,
        pinned = pinned,
        publishedAt = publishedAt,
        authorName = authorName,
        scope = scope,
        suspensionDate = suspensionDate
    )
}
