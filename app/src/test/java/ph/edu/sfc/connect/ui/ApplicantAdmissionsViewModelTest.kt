package ph.edu.sfc.connect.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ph.edu.sfc.connect.ui.admissions.ApplicantAdmissionsViewModel

class ApplicantAdmissionsViewModelTest {
    @Test
    fun unconfiguredPortalDoesNotSendOrInventApplicantInformation() {
        val viewModel = ApplicantAdmissionsViewModel(repository = null)

        viewModel.resolveCampus()
        val state = viewModel.uiState.value

        assertEquals(false, state.isConfigured)
        assertNull(state.landing)
        assertEquals(null, state.draftReference)
        assertEquals(null, state.applicationStatus)
        assert(state.message?.contains("No application data has been sent") == true)
    }

    @Test
    fun draftAndStatusActionsStayDisconnectedWithoutRepository() {
        val viewModel = ApplicantAdmissionsViewModel(repository = null)

        viewModel.startApplication()
        viewModel.resumeSavedDraft()
        viewModel.checkStatus()

        assertNull(viewModel.uiState.value.draftToken)
        assertNull(viewModel.uiState.value.draft)
        assertNull(viewModel.uiState.value.applicationStatus)
    }

    @Test
    fun sensitiveCredentialDisplayCanBeHiddenWithoutChangingOtherState() {
        val viewModel = ApplicantAdmissionsViewModel(repository = null)
        viewModel.updateTrackingCode("secret-demo-value")
        viewModel.clearSensitiveDisplay()

        assertEquals("", viewModel.uiState.value.trackingCode)
    }
}
