package ph.edu.sfc.connect.ui.parent

import java.math.BigDecimal
import ph.edu.sfc.connect.domain.model.ParentAssessment

/** Client-side guard only; the API rechecks ownership and the live outstanding balance. */
internal fun validateParentPaymentInput(
    assessment: ParentAssessment?,
    amountText: String,
    method: String
): String? {
    if (assessment == null || assessment.id.isNullOrBlank()) return "Choose a valid assessment."
    if (!assessment.balance.isFinite() || assessment.balance <= 0.0) return "This assessment has no outstanding balance."
    if (method !in setOf("GCASH", "MAYA")) return "Choose GCash or Maya for the QA demo."
    val amount = amountText.trim().toBigDecimalOrNull()
        ?: return "Enter a valid payment amount."
    if (amount.scale().coerceAtLeast(0) > 2) return "Enter no more than two decimal places."
    if (amount <= BigDecimal.ZERO || amount > BigDecimal("1000000")) return "Enter an amount from ₱0.01 to ₱1,000,000.00."
    val balance = BigDecimal.valueOf(assessment.balance)
    if (amount > balance.add(BigDecimal("0.005"))) return "The amount cannot exceed this assessment's current balance."
    return null
}
