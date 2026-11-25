package ph.edu.sfc.connect.ui.elections

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ElectionAdminViewModelTest {
    @Test fun unconfiguredCommissionDoesNotInventElections() {
        val vm = ElectionAdminViewModel(repository = null)
        vm.refresh()
        assertFalse(vm.state.value.configured)
        assertTrue(vm.state.value.elections.isEmpty())
        assertTrue(vm.state.value.error?.contains("approved school API") == true)
    }
}
