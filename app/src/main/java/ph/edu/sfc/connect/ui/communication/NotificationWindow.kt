package ph.edu.sfc.connect.ui.communication

import ph.edu.sfc.connect.domain.model.NotificationItem
import ph.edu.sfc.connect.domain.repository.NotificationPage

/**
 * Tracks the server's offset separately from the number of unique rows kept in
 * memory. A newly-created notification can shift an offset page and cause an
 * overlap; deduplication must not cause the next request to repeat that page.
 */
internal data class NotificationWindow(
    val items: List<NotificationItem>,
    val total: Int,
    val nextOffset: Int,
    val unreadCount: Int
) {
    val hasMore: Boolean
        get() = nextOffset < total

    fun append(page: NotificationPage): NotificationWindow {
        val seenIds = items.mapTo(mutableSetOf()) { it.id }
        val merged = items + page.items.filter { seenIds.add(it.id) }
        val safeTotal = page.total.coerceAtLeast(0)
        val consumedOffset = if (page.items.isEmpty()) {
            maxOf(nextOffset, safeTotal)
        } else {
            nextOffset + page.items.size
        }
        return NotificationWindow(
            items = merged,
            total = safeTotal,
            nextOffset = consumedOffset,
            unreadCount = page.unreadCount.coerceAtLeast(0)
        )
    }

    companion object {
        fun first(page: NotificationPage) = NotificationWindow(
            items = page.items.distinctBy { it.id },
            total = page.total.coerceAtLeast(0),
            nextOffset = page.items.size,
            unreadCount = page.unreadCount.coerceAtLeast(0)
        )
    }
}
