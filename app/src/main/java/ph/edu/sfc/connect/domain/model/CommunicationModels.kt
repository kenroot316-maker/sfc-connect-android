package ph.edu.sfc.connect.domain.model

/** User-scoped inbox item. Dates remain ISO-8601 strings at the API boundary. */
data class NotificationItem(
    val id: String,
    val type: String,
    val title: String,
    val body: String?,
    val link: String?,
    val readAt: String?,
    val createdAt: String
) {
    val isRead: Boolean get() = readAt != null
}

data class Announcement(
    val id: String,
    val title: String,
    val body: String,
    val audience: List<String>,
    val pinned: Boolean,
    val publishedAt: String,
    val authorName: String,
    val scope: String,
    val suspensionDate: String? = null
)
