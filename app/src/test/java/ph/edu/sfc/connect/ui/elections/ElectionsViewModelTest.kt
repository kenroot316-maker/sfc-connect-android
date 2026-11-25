package ph.edu.sfc.connect.ui.elections

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ElectionsViewModelTest {
    @Test fun unconfiguredStudentDoesNotInventElections() {
        val vm = ElectionsViewModel(repository = null, role = "STUDENT")
        vm.refresh()
        assertFalse(vm.state.value.configured)
        assertTrue(vm.state.value.elections.isEmpty())
        assertTrue(vm.state.value.error?.contains("approved school API") == true)
    }

    @Test fun unsupportedRoleCannotOpenVoterWorkspace() {
        val vm = ElectionsViewModel(repository = null, role = "ACCOUNTING")
        vm.refresh()
        assertTrue(vm.state.value.elections.isEmpty())
        assertTrue(vm.state.value.error?.contains("eligible student") == true)
    }

    @Test fun stateStartsWithNoSelectedCandidates() {
        val vm = ElectionsViewModel(repository = null, role = "PARENT")
        assertEquals(emptyMap<String, List<String>>(), vm.state.value.selections)
    }
}
