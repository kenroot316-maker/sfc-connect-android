package ph.edu.sfc.connect.domain.model

/**
 * Applicant-side checklist counts based on the admissions API's material states.
 * UPLOADED means an upload or applicant declaration was recorded; it does not
 * mean a registrar has approved the document.
 */
data class ApplicantDocumentReadiness(
    val requiredCount: Int,
    val actionRecordedCount: Int,
    val actionNeededCount: Int,
    val deferredCount: Int,
    val schoolHandledCount: Int,
    val awaitingConfirmationCount: Int
) {
    val allRequiredActionsRecorded: Boolean
        get() = requiredCount > 0 && actionNeededCount == 0 && deferredCount == 0 &&
            awaitingConfirmationCount == 0
}

object ApplicantDocumentReadinessCalculator {
    fun calculate(documents: List<AdmissionDocument>): ApplicantDocumentReadiness {
        val required = documents.filter { it.required }
        val recorded = required.count { it.status.trim().uppercase() == "UPLOADED" }
        val actionNeeded = required.count {
            it.status.trim().uppercase() == "EXPECTED" || it.status.trim().uppercase() == "DECLARED"
        }
        val deferred = required.count { it.status.trim().uppercase() == "DEFERRED" }
        val schoolHandled = required.count { it.status.trim().uppercase() == "REQUESTED" }
        val awaiting = required.size - recorded - actionNeeded - deferred - schoolHandled
        return ApplicantDocumentReadiness(
            requiredCount = required.size,
            actionRecordedCount = recorded,
            actionNeededCount = actionNeeded,
            deferredCount = deferred,
            schoolHandledCount = schoolHandled,
            awaitingConfirmationCount = awaiting
        )
    }
}
