package ph.edu.sfc.connect.ui.finance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale
import ph.edu.sfc.connect.domain.model.FinanceStatementPayment
import ph.edu.sfc.connect.domain.model.StudentFinanceStatement

private val StatementBrown = Color(0xFF3F2A20)
private val StatementMuted = Color(0xFF806E62)
private val StatementGreen = Color(0xFF2D684D)
private val StatementRed = Color(0xFF9A3B31)
private val StatementGold = Color(0xFFB68D4E)
private val StatementMoney = NumberFormat.getCurrencyInstance(Locale("en", "PH"))

@Composable
internal fun FinanceStudentStatementDialog(
    state: FinanceOperationsUiState,
    viewModel: FinanceOperationsViewModel,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }
    var studentMenu by remember { mutableStateOf(false) }
    val selectedStudent = state.students.firstOrNull { it.id == studentId }
    val statement = state.statement?.takeIf { it.studentId == studentId }

    AlertDialog(
        onDismissRequest = { if (!state.loadingStatement) onDismiss() },
        title = { Text("Student account statement", color = StatementBrown, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 610.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    "Search the campus student directory. Statement figures are read from the server ledger and include confirmed payment allocations only.",
                    color = StatementMuted,
                    fontSize = 10.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            studentId = ""
                            viewModel.clearStudentStatement()
                        },
                        label = { Text("Student name or LRN") },
                        singleLine = true,
                        enabled = !state.loadingStatement,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        enabled = !state.loadingStudents && !state.loadingStatement,
                        onClick = { viewModel.searchStudents(query) }
                    ) { Text(if (state.loadingStudents) "…" else "Search") }
                }
                Box {
                    OutlinedButton(
                        enabled = !state.loadingStudents && !state.loadingStatement,
                        onClick = { studentMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            selectedStudent?.let {
                                it.displayName + (it.lrn?.let { lrn -> " · $lrn" } ?: "")
                            } ?: "Select student"
                        )
                    }
                    DropdownMenu(expanded = studentMenu, onDismissRequest = { studentMenu = false }) {
                        state.students.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.displayName + (option.lrn?.let { " · $it" } ?: "")) },
                                onClick = {
                                    studentId = option.id
                                    studentMenu = false
                                    viewModel.clearStudentStatement()
                                }
                            )
                        }
                        if (state.students.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("No learners in the current results. Search first.") },
                                onClick = { studentMenu = false },
                                enabled = false
                            )
                        }
                    }
                }
                Button(
                    enabled = studentId.isNotBlank() && !state.loadingStatement,
                    onClick = { viewModel.loadStudentStatement(studentId) },
                    colors = ButtonDefaults.buttonColors(containerColor = StatementBrown)
                ) {
                    Text(if (state.loadingStatement) "Loading statement…" else "Load account statement")
                }
                if (state.loadingStatement) {
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = StatementGold)
                }
                state.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                }
                statement?.let { AccountStatementContent(it) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss, enabled = !state.loadingStatement) { Text("Close") } }
    )
}

@Composable
private fun AccountStatementContent(statement: StudentFinanceStatement) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Divider(color = Color(0xFFE8DED0))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(statement.studentName, color = StatementBrown, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            Text("LRN: ${statement.lrn ?: "Not recorded"}", color = StatementMuted, fontSize = 10.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatementMetric("ASSESSED", statement.totalAssessed, Modifier.weight(1f))
            StatementMetric("PAID", statement.totalPaidConfirmed, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatementMetric("OUTSTANDING", statement.totalOutstanding, Modifier.weight(1f), StatementRed)
            StatementMetric("CREDIT / ADVANCE", statement.creditAdvance, Modifier.weight(1f), StatementGreen)
        }
        Divider(color = Color(0xFFE8DED0))
        Text("ASSESSMENT DETAIL", color = StatementMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        if (statement.items.isEmpty()) {
            Text("No fee assessments are recorded for this student.", color = StatementMuted, fontSize = 11.sp)
        } else {
            statement.items.groupBy { it.academicYearCode }.forEach { (year, items) ->
                Text(year, color = StatementBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                items.forEach { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F6F0)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.name, color = StatementBrown, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Assessed ${StatementMoney.format(item.amount)}", color = StatementMuted, fontSize = 9.sp)
                                Text("Paid ${StatementMoney.format(item.paid)}", color = StatementGreen, fontSize = 9.sp)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Balance", color = StatementMuted, fontSize = 9.sp)
                                Text(
                                    StatementMoney.format(item.outstanding),
                                    color = if (item.outstanding > 0.0) StatementRed else StatementGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }
        Divider(color = Color(0xFFE8DED0))
        Text("PAYMENT HISTORY", color = StatementMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        if (statement.payments.isEmpty()) {
            Text("No payment receipts are recorded for this student.", color = StatementMuted, fontSize = 11.sp)
        } else {
            Text("Most recent ${statement.payments.size} receipt records returned by the finance ledger.", color = StatementMuted, fontSize = 9.sp)
            statement.payments.forEach { payment -> StatementPaymentCard(payment) }
        }
    }
}

@Composable
private fun StatementMetric(label: String, amount: Double, modifier: Modifier, valueColor: Color = StatementBrown) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF6F0E6)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, color = StatementMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Text(StatementMoney.format(amount), color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun StatementPaymentCard(payment: FinanceStatementPayment) {
    val statusColor = when (payment.status.uppercase()) {
        "CONFIRMED" -> StatementGreen
        "PENDING" -> StatementGold
        else -> StatementRed
    }
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(10.dp)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("OR ${payment.orNumber}", color = StatementBrown, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("${payment.paidAt.take(10)} · ${payment.method.replace('_', ' ')}", color = StatementMuted, fontSize = 9.sp)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(StatementMoney.format(payment.amount), color = StatementBrown, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    Text(payment.status, color = statusColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (payment.allocations.isNotEmpty()) {
                Divider(color = Color(0xFFE8DED0))
                payment.allocations.forEach { allocation ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(allocation.itemName, color = StatementMuted, fontSize = 9.sp, modifier = Modifier.weight(1f))
                        Text(StatementMoney.format(allocation.amount), color = StatementBrown, fontSize = 9.sp)
                    }
                }
            }
            if (payment.unallocated > 0.0) {
                Text(
                    "Unallocated credit / advance: ${StatementMoney.format(payment.unallocated)}",
                    color = StatementGreen,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
