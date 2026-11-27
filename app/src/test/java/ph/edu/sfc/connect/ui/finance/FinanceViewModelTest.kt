package ph.edu.sfc.connect.ui.finance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import ph.edu.sfc.connect.domain.model.isFinanceBulkTargetCountAllowed
import ph.edu.sfc.connect.domain.model.isSingleAssessmentYearSupported
import org.junit.Test

class FinanceViewModelTest {
    @Test
    fun bulkAssessmentTargetGuardRejectsEmptyAndOverLimitScopes() {
        assertTrue(isFinanceBulkTargetCountAllowed(1))
        assertTrue(isFinanceBulkTargetCountAllowed(500))
        assertTrue(!isFinanceBulkTargetCountAllowed(0))
        assertTrue(!isFinanceBulkTargetCountAllowed(501))
        assertTrue(!isFinanceBulkTargetCountAllowed(-1))
    }

    @Test
    fun singleAssessmentYearGuardOnlyAllowsLatestStartingApiYear() {
        assertTrue(isSingleAssessmentYearSupported("latest-year", "latest-year"))
        assertTrue(!isSingleAssessmentYearSupported("historical-year", "latest-year"))
        assertTrue(!isSingleAssessmentYearSupported("latest-year", null))
        assertTrue(!isSingleAssessmentYearSupported("", "latest-year"))
    }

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

    @Test
    fun invalidCollectionDateIsRejectedBeforeRequestingData() {
        val viewModel = FinanceViewModel(repository = null)

        viewModel.updateCollectionDay("not-a-date")
        viewModel.applyCollectionFilters()

        assertEquals("not-a-date", viewModel.state.value.collectionDay)
        assertTrue(viewModel.state.value.error?.contains("valid collection date") == true)
    }

    @Test
    fun collectionReceiptRangeInputsAreRetained() {
        val viewModel = FinanceViewModel(repository = null)

        viewModel.updateOrFrom("OR-0010")
        viewModel.updateOrTo("OR-0020")

        assertEquals("OR-0010", viewModel.state.value.orFrom)
        assertEquals("OR-0020", viewModel.state.value.orTo)
    }

    @Test
    fun clearCollectionFiltersResetsAllFilterFields() {
        val viewModel = FinanceViewModel(repository = null)

        viewModel.updateCollectionDay("2026-11-26")
        viewModel.updateOrFrom("OR-0010")
        viewModel.updateOrTo("OR-0020")
        viewModel.clearCollectionFilters()

        assertEquals("", viewModel.state.value.collectionDay)
        assertEquals("", viewModel.state.value.orFrom)
        assertEquals("", viewModel.state.value.orTo)
    }
}
