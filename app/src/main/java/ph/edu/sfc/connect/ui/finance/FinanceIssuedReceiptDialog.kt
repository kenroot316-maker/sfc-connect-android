package ph.edu.sfc.connect.ui.finance

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import java.text.NumberFormat
import java.util.Locale
import ph.edu.sfc.connect.domain.model.FinanceRecordedReceipt

private val ReceiptDialogBrown = Color(0xFF3F2A20)
private val ReceiptDialogMuted = Color(0xFF806E62)

@Composable
internal fun FinanceIssuedReceiptDialog(
    receipt: FinanceRecordedReceipt,
    studentName: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var actionError by remember(receipt.id) { mutableStateOf<String?>(null) }
    val pdfData = remember(receipt.id, studentName) {
        FinanceReceiptPdfData(
            orNumber = receipt.orNumber,
            studentName = studentName,
            amount = receipt.amount,
            method = receipt.method,
            status = receipt.status,
            paidAt = receipt.paidAt,
            allocations = receipt.allocations,
            unallocated = receipt.unallocated
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Official receipt issued") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("OR ${receipt.orNumber}", color = ReceiptDialogBrown, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text("Received from: $studentName", fontSize = 12.sp)
                Text("Amount: ${NumberFormat.getCurrencyInstance(Locale("en", "PH")).format(receipt.amount)} · ${receipt.method.replace('_', ' ')}")
                Text("Status: ${receipt.status}", color = ReceiptDialogMuted, fontSize = 10.sp)
                if (receipt.allocations.isNotEmpty()) {
                    HorizontalDivider()
                    receipt.allocations.forEach { line ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(line.itemName, fontSize = 10.sp, modifier = Modifier.weight(1f))
                            Text(NumberFormat.getCurrencyInstance(Locale("en", "PH")).format(line.amount), fontSize = 10.sp)
                        }
                    }
                }
                if (receipt.unallocated > 0.005) {
                    Text("Credit / advance: ${NumberFormat.getCurrencyInstance(Locale("en", "PH")).format(receipt.unallocated)}", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Text("You can save a PDF copy, share it securely, or open the Android print dialog.", color = ReceiptDialogMuted, fontSize = 10.sp)
                actionError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp) }
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            runCatching {
                                val generated = createFinanceReceiptPdf(context, pdfData)
                                shareFinanceReceiptPdf(context, generated.file)
                            }.onFailure { actionError = it.message ?: "The receipt PDF could not be shared." }
                        }
                    ) { Text("Share PDF") }
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            runCatching {
                                val generated = createFinanceReceiptPdf(context, pdfData)
                                printFinanceReceiptPdf(context, generated)
                            }.onFailure { actionError = it.message ?: "The print dialog could not be opened." }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ReceiptDialogBrown)
                    ) { Text("Print / Save PDF") }
                }
                TextButton(onClick = onDismiss) { Text("Done") }
            }
        }
    )
}
