package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.Announcement
import ph.edu.sfc.connect.domain.model.NotificationItem

/**
 * Read-only school data boundary plus user-owned notification acknowledgements.
 * Campus context and identity are supplied by the authenticated session; the
 * backend remains authoritative for tenant isolation and role permissions.
 */
interface SchoolDataRepository {
    suspend fun notifications(limit: Int = 20, offset: Int = 0, unreadOnly: Boolean = false): Result<NotificationPage>
    suspend fun unreadCount(): Result<Int>
    suspend fun markNotificationRead(id: String): Result<Int>
    suspend fun markAllNotificationsRead(): Result<Int>
    suspend fun announcements(limit: Int = 50): Result<List<Announcement>>
    /** Current active class-suspension announcement, or null when none is active. */
    suspend fun activeSuspension(): Result<Announcement?> = Result.success(null)
}

data class NotificationPage(
    val items: List<NotificationItem>,
    val total: Int,
    val unreadCount: Int
)
