package ph.edu.sfc.connect.domain.model

enum class ApplicantDraftSaveReconciliation {
    SERVER_MATCHES_SUBMITTED_VALUES,
    SERVER_RESPONSE_DIFFERS
}

object ApplicantDraftSaveReconciler {
    fun reconcile(
        submittedValues: ApplicantDraftValues,
        serverValues: ApplicantDraftValues,
        latestLocalValues: ApplicantDraftValues
    ): ApplicantDraftSaveReconciliation {
        return if (submittedValues == serverValues && submittedValues == latestLocalValues) {
            ApplicantDraftSaveReconciliation.SERVER_MATCHES_SUBMITTED_VALUES
        } else {
            ApplicantDraftSaveReconciliation.SERVER_RESPONSE_DIFFERS
        }
    }
}
