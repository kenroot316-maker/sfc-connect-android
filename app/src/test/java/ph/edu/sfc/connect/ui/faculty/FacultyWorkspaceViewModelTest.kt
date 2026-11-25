package ph.edu.sfc.connect.ui.faculty

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FacultyWorkspaceViewModelTest {
    @Test fun unconfiguredFacultyWorkspaceDoesNotInventAssignments() {
        val viewModel = FacultyWorkspaceViewModel(repository = null, role = "FACULTY")
        viewModel.refresh()
        val state = viewModel.uiState.value
        assertFalse(state.isConfigured)
        assertTrue(state.assignedLoads.isEmpty())
        assertTrue(state.errorMessage?.contains("approved school API") == true)
    }

    @Test fun nonFacultyCannotUseFacultyWorkspace() {
        val viewModel = FacultyWorkspaceViewModel(repository = null, role = "STUDENT")
        viewModel.refresh()
        assertTrue(viewModel.uiState.value.assignedLoads.isEmpty())
        assertTrue(viewModel.uiState.value.errorMessage?.contains("only to faculty") == true)
    }

    @Test fun roleMatchIsExact() {
        val lowercase = FacultyWorkspaceViewModel(repository = null, role = "faculty")
        lowercase.refresh()
        assertTrue(lowercase.uiState.value.errorMessage?.contains("only to faculty") == true)
    }
}
