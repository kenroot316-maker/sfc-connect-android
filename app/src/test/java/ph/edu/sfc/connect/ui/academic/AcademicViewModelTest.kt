package ph.edu.sfc.connect.ui.academic

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicViewModelTest {
    @Test fun unconfiguredViewModelDoesNotInventAcademicRecords() {
        val viewModel = AcademicViewModel(repository = null, role = "FACULTY")
        viewModel.refresh()
        val state = viewModel.uiState.value
        assertFalse(state.isConfigured)
        assertTrue(state.years.isEmpty())
        assertTrue(state.sections.isEmpty())
        assertTrue(state.subjects.isEmpty())
        assertTrue(state.faculty.isEmpty())
        assertTrue(state.loads.isEmpty())
        assertTrue(state.errorMessage?.contains("approved school API") == true)
    }

    @Test fun studentCannotOpenAcademicCatalogue() {
        val viewModel = AcademicViewModel(repository = null, role = "STUDENT")
        viewModel.refresh()
        assertTrue(viewModel.uiState.value.errorMessage?.contains("not permitted") == true)
    }
}
