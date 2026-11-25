package ph.edu.sfc.connect.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ph.edu.sfc.connect.ui.admissions.AdmissionAdminViewModel

class AdmissionAdminViewModelTest {
    @Test
    fun disconnectedDeskDoesNotInventWindowsOrApplications() {
        val viewModel = AdmissionAdminViewModel(repository = null, role = "REGISTRAR")

        viewModel.refresh()

        val state = viewModel.uiState.value
        assertEquals(false, state.isConfigured)
        assertEquals(emptyList<Any>(), state.windows)
        assertEquals(emptyList<Any>(), state.applications)
        assertEquals(0, state.total)
        assert(state.errorMessage?.contains("No applicant records have been requested") == true)
    }

    @Test
    fun unsupportedRoleCannotOpenDesk() {
        val viewModel = AdmissionAdminViewModel(repository = null, role = "FACULTY")

        viewModel.refresh()
        viewModel.openApplication("app-1")

        assertNull(viewModel.uiState.value.selectedApplication)
        assert(viewModel.uiState.value.errorMessage?.contains("cannot read admissions") == true)
    }
}
