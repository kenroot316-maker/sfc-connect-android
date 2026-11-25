package ph.edu.sfc.connect.ui.student

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentWorkspaceViewModelTest {
    @Test fun unconfiguredStudentDoesNotInventRecords() {
        val vm = StudentWorkspaceViewModel(repository = null, role = "STUDENT")
        vm.refresh()
        val state = vm.uiState.value
        assertFalse(state.isConfigured)
        assertTrue(state.profile == null && state.grades == null && state.schedule == null && state.attendance == null)
        assertTrue(state.errorMessage?.contains("approved school API") == true)
    }

    @Test fun nonStudentCannotUseStudentWorkspace() {
        val vm = StudentWorkspaceViewModel(repository = null, role = "PARENT")
        vm.refresh()
        assertTrue(vm.uiState.value.profile == null)
        assertTrue(vm.uiState.value.errorMessage?.contains("only to student") == true)
    }
}
