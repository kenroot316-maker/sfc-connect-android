package ph.edu.sfc.connect.ui.audit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuditViewModelTest {
    @Test
    fun missingRepositoryDoesNotInventAuditRecords() {
        val viewModel = AuditViewModel(repository = null)
        viewModel.refresh()
        assertTrue(viewModel.state.value.rows.isEmpty())
        assertNotNull(viewModel.state.value.error)
        assertTrue(viewModel.state.value.error!!.contains("not configured"))
    }

    @Test
    fun filterInputsAreRetained() {
        val viewModel = AuditViewModel(repository = null)
        viewModel.updateQuery("grade")
        viewModel.updateEntity("Student")
        viewModel.updateAction("UPDATE")
        viewModel.updateCampus("campus-1")
        assertEquals("grade", viewModel.state.value.query)
        assertEquals("Student", viewModel.state.value.entity)
        assertEquals("UPDATE", viewModel.state.value.action)
        assertEquals("campus-1", viewModel.state.value.campusId)
    }
}
