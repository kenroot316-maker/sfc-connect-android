package ph.edu.sfc.connect.ui.finance

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import ph.edu.sfc.connect.domain.model.FinancePaymentInput
import ph.edu.sfc.connect.domain.model.FinancePaymentRecord
import ph.edu.sfc.connect.domain.model.FinanceRecordedReceipt

private val ReissueMoney = NumberFormat.getCurrencyInstance(Locale("en", "PH"))
private val ReissueBrown = Color(0xFF3F2A20)
private val ReissueMuted = Color(0xFF806E62)

@Composable
internal fun FinanceReplaceReceiptDialog(
    state: FinanceOperationsUiState,
    viewModel: FinanceOperationsViewModel,
    original: FinancePaymentRecord,
    onDismiss: () -> Unit,
    onIssued: (FinanceRecordedReceipt) -> Unit
) {
    val scope = rememberCoroutineScope()
    var note by remember(original.id) {
        mutableStateOf("Replacement for voided OR ${original.orNumber}")
    }
    var allowOverpayment by remember(original.id) { mutableStateOf(false) }
    var review by remember(original.id) { mutableStateOf(false) }
    val outstanding = state.assessments
        .filter { it.studentId == original.studentId }
        .sumOf { it.outstanding }
    val balanceLoadedForStudent = state.assessmentsStudentId == original.studentId
    val exceedsOutstanding = balanceLoadedForStudent && original.amount > outstanding + 0.005
    val canProceed = balanceLoadedForStudent && !state.loadingAssessments &&
        (!exceedsOutstanding || allowOverpayment) &&
        note.isNotBlank()

    LaunchedEffect(original.id) {
        viewModel.loadAssessments(original.studentId)
    }

    AlertDialog(
        onDismissRequest = { if (!state.saving) onDismiss() },
        title = { Text(if (review) "Confirm replacement OR" else "Replace voided official receipt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("OR ${original.orNumber}", color = ReissueBrown, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text("${original.studentName} · ${original.lrn ?: "LRN not recorded"}", color = ReissueMuted, fontSize = 11.sp)
                Text(
                    "The original OR is already VOIDED and will remain in the audit trail. This action issues a new OR for the same recorded payment; it does not mean collecting the funds again.",
                    color = ReissueMuted,
                    fontSize = 10.sp
                )
                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Original amount", color = ReissueMuted, fontSize = 10.sp)
                    Text(ReissueMoney.format(original.amount), color = ReissueBrown, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Original method", color = ReissueMuted, fontSize = 10.sp)
                    Text(original.method.replace('_', ' '), color = ReissueBrown, fontWeight = FontWeight.Bold)
                }
                if (state.loadingAssessments) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("Checking current outstanding balance…", color = ReissueMuted, fontSize = 10.sp)
                } else if (balanceLoadedForStudent) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Current outstanding", color = ReissueMuted, fontSize = 10.sp)
                        Text(ReissueMoney.format(outstanding), color = ReissueBrown, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text("The current balance could not be verified. Replacement is disabled until the assessment lookup succeeds.", color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                    TextButton(enabled = !state.loadingAssessments, onClick = { viewModel.loadAssessments(original.studentId) }) {
                        Text("Retry balance lookup")
                    }
                }
                if (exceedsOutstanding && !state.loadingAssessments && balanceLoadedForStudent) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5E6))) {
                        Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "The original amount is now higher than the outstanding balance. The difference will become student credit/advance.",
                                color = ReissueMuted,
                                fontSize = 10.sp
                            )
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Checkbox(checked = allowOverpayment, onCheckedChange = { allowOverpayment = it }, enabled = !state.saving)
                                Text("Allow the excess as account credit", color = ReissueBrown, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Replacement note") },
                    minLines = 2,
                    enabled = !state.saving,
                    modifier = Modifier.fillMaxWidth()
                )
                if (review) {
                    Text(
                        "A fresh campus OR number will be minted. The new payment will be CONFIRMED and allocated against the student's currently outstanding fee items. No automatic retry is performed.",
                        color = ReissueBrown,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp) }
            }
        },
        confirmButton = {
            Button(
                enabled = !state.saving && canProceed,
                onClick = {
                    if (!review) {
                        review = true
                    } else {
                        val input = FinancePaymentInput(
                            studentId = original.studentId,
                            assessmentId = null,
                            amount = original.amount,
                            method = original.method,
                            reference = original.reference,
                            note = note.trim(),
                            allowOverpayment = allowOverpayment,
                            reissueOfId = original.id
                        )
                        scope.launch {
                            val receipt = viewModel.recordPayment(input)
                            if (receipt != null) onIssued(receipt)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ReissueBrown)
            ) {
                Text(if (state.saving) "Issuing…" else if (review) "Issue replacement OR" else "Review replacement")
            }
        },
        dismissButton = {
            TextButton(enabled = !state.saving, onClick = { if (review) review = false else onDismiss() }) {
                Text(if (review) "Back" else "Cancel")
            }
        }
    )
}
