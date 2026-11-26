package ph.edu.sfc.connect.ui.finance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceViewModelTest {
    @Test
    fun missingRepositoryDoesNotInventFinanceRecords() {
        val viewModel = FinanceViewModel(repository = null)

        viewModel.refresh()

        assertEquals(null, viewModel.state.value.overview)
        assertNotNull(viewModel.state.value.error)
        assertTrue(viewModel.state.value.error!!.contains("not available"))
    }

    @Test
    fun reportTabsRemainSelectableWithoutConfiguredService() {
        val viewModel = FinanceViewModel(repository = null)

        viewModel.selectSection(FinanceSection.COLLECTIONS)
        assertEquals(FinanceSection.COLLECTIONS, viewModel.state.value.section)
        assertNotNull(viewModel.state.value.error)

        viewModel.selectSection(FinanceSection.AGING)
        assertEquals(FinanceSection.AGING, viewModel.state.value.section)
        assertNotNull(viewModel.state.value.error)
    }
}
