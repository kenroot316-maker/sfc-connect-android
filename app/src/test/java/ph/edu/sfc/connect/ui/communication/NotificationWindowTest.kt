package ph.edu.sfc.connect.ui.communication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ph.edu.sfc.connect.domain.model.NotificationItem
import ph.edu.sfc.connect.domain.repository.NotificationPage

class NotificationWindowTest {
    @Test
    fun overlappingPagesAreDeduplicatedWithoutRepeatingTheServerOffset() {
        val first = NotificationWindow.first(
            NotificationPage(
                items = listOf(notification("n-1"), notification("n-2")),
                total = 5,
                unreadCount = 4
            )
        )

        val second = first.append(
            NotificationPage(
                // A new row inserted between requests can shift the offset window.
                items = listOf(notification("n-2"), notification("n-3")),
                total = 5,
                unreadCount = 3
            )
        )

        assertEquals(listOf("n-1", "n-2", "n-3"), second.items.map { it.id })
        assertEquals(4, second.nextOffset) // two server rows consumed, even though one overlapped
        assertEquals(3, second.unreadCount)
        assertTrue(second.hasMore)

        val last = second.append(
            NotificationPage(
                items = listOf(notification("n-4")),
                total = 5,
                unreadCount = 2
            )
        )
        assertEquals(5, last.nextOffset)
        assertFalse(last.hasMore)
    }

    @Test
    fun emptyServerPageEndsPaginationInsteadOfRetryingTheSameOffset() {
        val current = NotificationWindow.first(
            NotificationPage(
                items = listOf(notification("n-1")),
                total = 3,
                unreadCount = 1
            )
        )

        val ended = current.append(
            NotificationPage(items = emptyList(), total = 3, unreadCount = 1)
        )

        assertEquals(3, ended.nextOffset)
        assertFalse(ended.hasMore)
    }

    private fun notification(id: String) = NotificationItem(
        id = id,
        type = "ANNOUNCEMENT",
        title = id,
        body = null,
        link = null,
        readAt = null,
        createdAt = "2026-11-27T00:00:00.000Z"
    )
}
