package ph.edu.sfc.connect.ui.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ph.edu.sfc.connect.domain.model.FinancePortalPayment
import ph.edu.sfc.connect.domain.model.FinancePortalPaymentTarget

private val DemoBrown = Color(0xFF3F2A20)
private val DemoMuted = Color(0xFF735541)

/** Isolated QA simulation only. No real payment-provider charge or money transfer occurs. */
@Composable
fun PortalDemoPaymentDialog(
    target: FinancePortalPaymentTarget?,
    payment: FinancePortalPayment?,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onStartPayment: (Double, String) -> Unit,
    onConfirmPayment: () -> Unit
) {
    if (target == null) return
    var amountText by remember(target.assessmentId) { mutableStateOf("%.2f".format(java.util.Locale.US, target.balance)) }
    var method by remember(target.assessmentId) { mutableStateOf("GCASH") }
    var validationError by remember(target.assessmentId) { mutableStateOf<String?>(null) }
    val confirmed = payment?.status == "CONFIRMED"
    val pending = payment?.status == "PENDING"

    AlertDialog(
        onDismissRequest = { if (!busy && !pending) onDismiss() },
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                if (payment == null) "Pay school fees (demo)" else if (confirmed) "Demo payment confirmed" else "Demo payment pending",
                color = DemoBrown,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "QA SIMULATION ONLY. No real GCash or Maya transaction is processed and no funds are transferred.",
                    color = DemoMuted,
                    fontSize = 12.sp
                )
                Text(target.label + " • Balance " + money(target.balance), color = DemoBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                if (payment == null) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; validationError = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Amount (PHP)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        enabled = !busy
                    )
                    Text("Payment channel", color = DemoMuted, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = method == "GCASH", onClick = { method = "GCASH" }, label = { Text("GCash") }, enabled = !busy)
                        FilterChip(selected = method == "MAYA", onClick = { method = "MAYA" }, label = { Text("Maya") }, enabled = !busy)
                    }
                } else {
                    Text("Simulated OR number: " + payment.orNumber, color = DemoBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Reference: " + (payment.reference ?: "—"), color = DemoMuted, fontSize = 12.sp)
                    Text("Amount: " + money(payment.amount) + " • " + payment.method, color = DemoBrown, fontSize = 13.sp)
                    Text("Status: " + payment.status, color = DemoMuted, fontSize = 12.sp)
                    if (pending) Text("The balance changes only after you confirm this simulated payment.", color = DemoMuted, fontSize = 12.sp)
                    if (confirmed) Text("The statement has been refreshed after confirmation.", color = DemoMuted, fontSize = 12.sp)
                }
                (error ?: validationError)?.let { Text(it, color = Color(0xFF9C3D32), fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = {
                    when {
                        confirmed -> onDismiss()
                        pending -> onConfirmPayment()
                        else -> {
                            val amount = amountText.trim().replace(",", "").toDoubleOrNull()
                            if (amount == null || !amount.isFinite() || amount <= 0.0 || amount > target.balance + 0.005) {
                                validationError = "Enter an amount above zero and no greater than the current outstanding balance."
                            } else onStartPayment(amount, method)
                        }
                    }
                }
            ) {
                Text(
                    when {
                        busy -> "Please wait…"
                        confirmed -> "Done"
                        pending -> "Confirm simulated payment"
                        else -> "Create demo payment"
                    },
                    color = DemoBrown
                )
            }
        },
        dismissButton = {
            if (!pending) TextButton(enabled = !busy, onClick = onDismiss) {
                Text(if (payment == null) "Cancel" else "Close", color = DemoMuted)
            }
        }
    )
}

private fun money(value: Double): String = "₱" + "%,.2f".format(java.util.Locale.US, value)
