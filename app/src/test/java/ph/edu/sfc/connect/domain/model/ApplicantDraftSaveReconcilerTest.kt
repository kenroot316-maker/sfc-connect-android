package ph.edu.sfc.connect.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ApplicantDraftSaveReconcilerTest {
    @Test
    fun confirmsOnlyWhenServerAndLatestLocalValuesMatchSubmittedVersion() {
        val values = ApplicantDraftValues(firstName = "Alex", lastName = "Sample")
        assertEquals(
            ApplicantDraftSaveReconciliation.SERVER_MATCHES_SUBMITTED_VALUES,
            ApplicantDraftSaveReconciler.reconcile(values, values, values)
        )
    }

    @Test
    fun detectsValuesOmittedByServerResponse() {
        val submitted = ApplicantDraftValues(firstName = "Alex", middleName = "")
        val server = submitted.copy(middleName = "Previously saved middle name")
        assertEquals(
            ApplicantDraftSaveReconciliation.SERVER_RESPONSE_DIFFERS,
            ApplicantDraftSaveReconciler.reconcile(submitted, server, submitted)
        )
    }

    @Test
    fun detectsEditsMadeAfterTheSaveRequestStarted() {
        val submitted = ApplicantDraftValues(firstName = "Alex")
        val latest = submitted.copy(lastName = "Newer edit")
        assertEquals(
            ApplicantDraftSaveReconciliation.SERVER_RESPONSE_DIFFERS,
            ApplicantDraftSaveReconciler.reconcile(submitted, submitted, latest)
        )
    }

    @Test
    fun detectsBothServerMismatchAndNewerLocalEdits() {
        val submitted = ApplicantDraftValues(firstName = "Alex")
        val server = submitted.copy(middleName = "Existing server value")
        val latest = submitted.copy(lastName = "Last-minute change")
        assertEquals(
            ApplicantDraftSaveReconciliation.SERVER_RESPONSE_DIFFERS,
            ApplicantDraftSaveReconciler.reconcile(submitted, server, latest)
        )
    }
}
