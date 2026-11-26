package ph.edu.sfc.connect.data.remote.communication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunicationDtoMappingTest {
    @Test
    fun notificationMapsWireFieldsAndReadState() {
        val item = NotificationDto(
            id = "notification-1",
            campusId = "campus-1",
            userId = "user-1",
            type = "ANNOUNCEMENT",
            title = "Campus update",
            body = "Classes resume tomorrow.",
            link = "/dashboard",
            readAt = null,
            createdAt = "2026-11-25T08:00:00.000Z"
        ).toDomain()

        assertEquals("notification-1", item.id)
        assertEquals("ANNOUNCEMENT", item.type)
        assertEquals("/dashboard", item.link)
        assertFalse(item.isRead)
    }

    @Test
    fun readNotificationIsMarkedFromReadTimestamp() {
        val item = NotificationDto(
            id = "notification-2",
            campusId = "campus-1",
            userId = "user-1",
            type = "GRADE_FINALIZED",
            title = "Grades posted",
            body = null,
            link = null,
            readAt = "2026-11-25T08:10:00.000Z",
            createdAt = "2026-11-25T08:00:00.000Z"
        ).toDomain()

        assertTrue(item.isRead)
    }

    @Test
    fun activeSuspensionMapsTheServerIssuedSuspensionDate() {
        val suspension = AnnouncementDto(
            id = "suspension-1",
            title = "[SUSPENSION] 2026-11-26",
            body = "Classes are suspended due to severe weather.",
            audience = listOf("ALL"),
            pinned = true,
            publishedAt = "2026-11-26T02:00:00.000Z",
            authorName = "Campus Admin",
            scope = "campus",
            suspensionDate = "2026-11-26"
        ).toDomain()

        assertEquals("2026-11-26", suspension.suspensionDate)
        assertTrue(suspension.pinned)
    }

    @Test
    fun announcementMapsPublishedContractWithoutInventingAudience() {
        val announcement = AnnouncementDto(
            id = "announcement-1",
            title = "Enrollment reminder",
            body = "Please check the registrar's notice.",
            audience = listOf("STUDENT", "PARENT"),
            pinned = true,
            publishedAt = "2026-11-25T08:00:00.000Z",
            authorName = "Registrar",
            scope = "campus"
        ).toDomain()

        assertEquals(listOf("STUDENT", "PARENT"), announcement.audience)
        assertTrue(announcement.pinned)
        assertEquals("campus", announcement.scope)
    }
}
