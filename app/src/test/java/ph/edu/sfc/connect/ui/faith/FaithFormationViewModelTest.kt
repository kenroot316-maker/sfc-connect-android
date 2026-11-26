package ph.edu.sfc.connect.ui.faith

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FaithFormationViewModelTest {
    @Test
    fun missingRepositoryShowsUnavailableStateWithoutInventingRecords() {
        val viewModel = FaithFormationViewModel(repository = null)

        viewModel.refresh()

        assertEquals(null, viewModel.state.value.overview)
        assertTrue(viewModel.state.value.events.isEmpty())
        assertTrue(viewModel.state.value.sacraments.isEmpty())
        assertTrue(viewModel.state.value.serviceLogs.isEmpty())
        assertNotNull(viewModel.state.value.error)
        assertTrue(viewModel.state.value.error!!.contains("not configured"))
    }
}
