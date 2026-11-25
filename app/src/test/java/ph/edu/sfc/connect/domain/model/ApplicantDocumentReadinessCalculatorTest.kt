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
    fun separatesVerifiedRecordedActionNeededAndUnknownRequiredDocuments() {
        val result = ApplicantDocumentReadinessCalculator.calculate(
            listOf(
                document(true, "VERIFIED"),
                document(true, "UPLOADED"),
                document(true, "REJECTED"),
                document(true, "SCHOOL_REVIEW"),
                document(false, "PENDING")
            )
        )

        assertEquals(4, result.requiredCount)
        assertEquals(1, result.verifiedCount)
        assertEquals(1, result.actionRecordedCount)
        assertEquals(1, result.actionNeededCount)
        assertEquals(1, result.awaitingReviewCount)
        assertFalse(result.allRequiredVerified)
    }

    @Test
    fun noRequiredDocumentsDoesNotClaimChecklistVerified() {
        val result = ApplicantDocumentReadinessCalculator.calculate(
            listOf(document(false, "VERIFIED"))
        )

        assertEquals(0, result.requiredCount)
        assertFalse(result.allRequiredVerified)
    }

    @Test
    fun allRequiredDocumentsMustHaveExplicitVerifiedStatuses() {
        val result = ApplicantDocumentReadinessCalculator.calculate(
            listOf(document(true, "ACCEPTED"), document(true, "APPROVED"))
        )

        assertTrue(result.allRequiredVerified)
    }
}
