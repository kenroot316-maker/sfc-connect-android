package ph.edu.sfc.connect.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplicantDocumentReadinessCalculatorTest {
    private fun document(required: Boolean, status: String) = AdmissionDocument(
        code = status + required,
        label = "Test document",
        description = null,
        guidance = null,
        mode = "UPLOAD",
        required = required,
        status = status,
        deferredUntil = null,
        reviewerNote = null,
        fileName = null,
        uploadedAt = null
    )

    @Test
    fun countsActualAdmissionsApiChecklistStatesWithoutCallingUploadVerified() {
        val result = ApplicantDocumentReadinessCalculator.calculate(
            listOf(
                document(true, "UPLOADED"),
                document(true, "EXPECTED"),
                document(true, "DEFERRED"),
                document(true, "REQUESTED"),
                document(true, "UNRECOGNIZED"),
                document(false, "EXPECTED")
            )
        )

        assertEquals(5, result.requiredCount)
        assertEquals(1, result.actionRecordedCount)
        assertEquals(1, result.actionNeededCount)
        assertEquals(1, result.deferredCount)
        assertEquals(1, result.schoolHandledCount)
        assertEquals(1, result.awaitingConfirmationCount)
        assertFalse(result.allRequiredActionsRecorded)
    }

    @Test
    fun noRequiredDocumentsDoesNotClaimChecklistComplete() {
        val result = ApplicantDocumentReadinessCalculator.calculate(
            listOf(document(false, "UPLOADED"))
        )

        assertEquals(0, result.requiredCount)
        assertFalse(result.allRequiredActionsRecorded)
    }

    @Test
    fun uploadedAndSchoolRequestedRequiredItemsHaveRecordedApplicantAction() {
        val result = ApplicantDocumentReadinessCalculator.calculate(
            listOf(document(true, "UPLOADED"), document(true, "REQUESTED"))
        )

        assertTrue(result.allRequiredActionsRecorded)
    }
}
