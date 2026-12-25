package ph.edu.sfc.connect.ui.communication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunicationViewModelTest {
    @Test
    fun missingRepositoryKeepsFeatureUnconfiguredAndDoesNotInventRecords() {
        val viewModel = CommunicationViewModel(repository = null)

        assertFalse(viewModel.uiState.value.isConfigured)
        assertEquals(emptyList<Any>(), viewModel.uiState.value.notifications)
        assertEquals(emptyList<Any>(), viewModel.uiState.value.announcements)

        viewModel.refresh()

        assertNotNull(viewModel.uiState.value.errorMessage)
        assertEquals(0, viewModel.uiState.value.unreadCount)
    }


    @Test
    fun announcementPublishingIsLimitedToCampusAndSuperAdministrators() {
        val student = CommunicationViewModel(repository = null, role = "STUDENT")
        val campusAdmin = CommunicationViewModel(repository = null, role = "CAMPUS_ADMIN")
        val principal = CommunicationViewModel(repository = null, role = "PRINCIPAL")

        assertFalse(student.uiState.value.canPublishAnnouncement)
        assertTrue(campusAdmin.uiState.value.canPublishAnnouncement)
        assertFalse(principal.uiState.value.canPublishAnnouncement)

        student.publishAnnouncement("Title", "Body", listOf("ALL"), pinned = false)
        assertFalse(student.uiState.value.isPublishingAnnouncement)
        assertNotNull(student.uiState.value.publicationErrorMessage)
    }

    @Test
    fun suspensionBroadcastUsesTheBackendRoleAllowlist() {
        val parent = CommunicationViewModel(repository = null, role = "PARENT")
        val registrar = CommunicationViewModel(repository = null, role = "REGISTRAR")
        val principal = CommunicationViewModel(repository = null, role = "PRINCIPAL")
        val faculty = CommunicationViewModel(repository = null, role = "FACULTY")

        assertFalse(parent.uiState.value.canBroadcastSuspension)
        assertTrue(registrar.uiState.value.canBroadcastSuspension)
        assertTrue(principal.uiState.value.canBroadcastSuspension)
        assertFalse(faculty.uiState.value.canBroadcastSuspension)

        faculty.publishSuspension("2026-12-01", "Weather advisory", listOf("JHS"))
        assertFalse(faculty.uiState.value.isPublishingSuspension)
        assertNotNull(faculty.uiState.value.publicationErrorMessage)
    }

    @Test
    fun communicationPermissionsRemainBoundToTheAuthenticatedRoleAfterReset() {
        val registrar = CommunicationViewModel(repository = null, role = "REGISTRAR")
        registrar.clearForSessionChange()

        assertFalse(registrar.uiState.value.canPublishAnnouncement)
        assertTrue(registrar.uiState.value.canBroadcastSuspension)
    }

    @Test
    fun sessionResetKeepsNoPreviousInboxRows() {
        val viewModel = CommunicationViewModel(repository = null)
        viewModel.refresh()
        viewModel.clearForSessionChange()

        assertEquals(emptyList<Any>(), viewModel.uiState.value.notifications)
        assertEquals(emptyList<Any>(), viewModel.uiState.value.announcements)
        assertEquals(0, viewModel.uiState.value.unreadCount)
        assertFalse(viewModel.uiState.value.isConfigured)
    }
}
