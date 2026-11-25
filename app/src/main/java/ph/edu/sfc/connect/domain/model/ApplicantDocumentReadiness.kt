package ph.edu.sfc.connect.domain.model

data class ApplicantDocumentReadiness(
    val requiredCount: Int,
    val verifiedCount: Int,
    val actionRecordedCount: Int,
    val actionNeededCount: Int,
    val awaitingReviewCount: Int
) {
    val allRequiredVerified: Boolean
        get() = requiredCount > 0 && verifiedCount == requiredCount &&
            actionRecordedCount == 0 && actionNeededCount == 0 && awaitingReviewCount == 0
}

object ApplicantDocumentReadinessCalculator {
    private val verifiedStatuses = setOf("ACCEPTED", "APPROVED", "VERIFIED", "RECEIVED")
    private val actionRecordedStatuses = setOf("UPLOADED", "DECLARED", "DEFERRED")
    private val actionNeededStatuses = setOf("PENDING", "MISSING", "REJECTED", "NOT_PROVIDED")

    fun calculate(documents: List<AdmissionDocument>): ApplicantDocumentReadiness {
        val required = documents.filter { it.required }
        val verified = required.count { it.status.trim().uppercase() in verifiedStatuses }
        val recorded = required.count { it.status.trim().uppercase() in actionRecordedStatuses }
        val actionNeeded = required.count { it.status.trim().uppercase() in actionNeededStatuses }
        val awaiting = required.size - verified - recorded - actionNeeded
        return ApplicantDocumentReadiness(
            requiredCount = required.size,
            verifiedCount = verified,
            actionRecordedCount = recorded,
            actionNeededCount = actionNeeded,
            awaitingReviewCount = awaiting
        )
    }
}
