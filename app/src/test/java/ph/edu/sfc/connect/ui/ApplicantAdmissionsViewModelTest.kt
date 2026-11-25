package ph.edu.sfc.connect.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ph.edu.sfc.connect.ui.admissions.ApplicantAdmissionsViewModel
import ph.edu.sfc.connect.ui.admissions.ApplicantDraftSaveStatus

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
    fun changingSchoolLevelClearsIncompatibleGradeAndProgramFields() {
        val viewModel = ApplicantAdmissionsViewModel(repository = null)

        viewModel.updateDraftField("levelType", "SHS")
        viewModel.updateDraftField("gradeLevel", "G11")
        viewModel.updateDraftField("track", "ACADEMIC")
        viewModel.updateDraftField("program", "STEM")
        viewModel.updateDraftField("levelType", "JHS")

        val values = viewModel.uiState.value.draftValues
        assertEquals("JHS", values.levelType)
        assertEquals("", values.gradeLevel)
        assertEquals("", values.track)
        assertEquals("", values.program)
        assertEquals("", values.department)
        assertEquals("", values.priorStrand)
    }

    @Test
    fun unconfiguredEditsAreNotClaimedAsLocallyRecoverable() {
        val viewModel = ApplicantAdmissionsViewModel(repository = null)

        viewModel.updateDraftField("firstName", "Alex")

        val state = viewModel.uiState.value
        assertEquals("Alex", state.draftValues.firstName)
        assertEquals(false, state.hasPendingLocalEdits)
        assertEquals(ApplicantDraftSaveStatus.LOCAL_RECOVERY_UNAVAILABLE, state.draftSaveStatus)
        assert(state.message?.contains("could not be saved to encrypted device recovery") == true)
    }

    @Test
    fun sectionSaveDoesNotAdvanceWhenAdmissionsIsDisconnected() {
        val viewModel = ApplicantAdmissionsViewModel(repository = null)
        var advanced = false

        viewModel.saveDraftThen { advanced = true }

        assertEquals(false, advanced)
        assertEquals(false, viewModel.uiState.value.isConfigured)
        assert(viewModel.uiState.value.message?.contains("No application data has been sent") == true)
    }

    @Test
    fun uploadBytesAreClearedWhenAdmissionsIsNotConfigured() {
        val viewModel = ApplicantAdmissionsViewModel(repository = null)
        val bytes = byteArrayOf(1, 2, 3, 4)

        viewModel.uploadDocument(
            requirementCode = "ID",
            fileName = "identity.pdf",
            contentType = "application/pdf",
            bytes = bytes
        )

        assertEquals(listOf<Byte>(0, 0, 0, 0), bytes.toList())
        assert(viewModel.uiState.value.message?.contains("No application data has been sent") == true)
    }

    @Test
    fun sensitiveCredentialDisplayCanBeHiddenWithoutChangingOtherState() {
        val viewModel = ApplicantAdmissionsViewModel(repository = null)
        viewModel.updateTrackingCode("secret-demo-value")
        viewModel.clearSensitiveDisplay()

        assertEquals("", viewModel.uiState.value.trackingCode)
    }
}
