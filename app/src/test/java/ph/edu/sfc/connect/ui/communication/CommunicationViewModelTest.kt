package ph.edu.sfc.connect.ui.communication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
