package ph.edu.sfc.connect.ui.parent

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentWorkspaceViewModelTest {
    @Test fun unconfiguredParentDoesNotInventChildren() {
        val vm = ParentWorkspaceViewModel(repository = null, role = "PARENT")
        vm.refresh()
        val state = vm.uiState.value
        assertFalse(state.isConfigured)
        assertTrue(state.children.isEmpty())
        assertTrue(state.selectedChild == null)
        assertTrue(state.errorMessage?.contains("approved school API") == true)
    }

    @Test fun nonParentCannotUseFamilyWorkspace() {
        val vm = ParentWorkspaceViewModel(repository = null, role = "STUDENT")
        vm.refresh()
        assertTrue(vm.uiState.value.children.isEmpty())
        assertTrue(vm.uiState.value.errorMessage?.contains("only to parent") == true)
    }
}
