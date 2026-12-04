package ph.edu.sfc.connect.ui.parent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ph.edu.sfc.connect.domain.model.ParentChildSummary
import ph.edu.sfc.connect.domain.model.FinancePortalPaymentTarget
import ph.edu.sfc.connect.domain.model.financePortalPaymentTargets
import ph.edu.sfc.connect.ui.finance.PortalDemoPaymentDialog
import java.text.DateFormat
import java.util.Date

private val ParentBrown = Color(0xFF3F2A20)
private val ParentMuted = Color(0xFF735541)
private val ParentIvory = Color(0xFFF8F5EF)
private val ParentGold = Color(0xFFB68D4E)

@Composable
fun ParentWorkspaceScreen(viewModel: ParentWorkspaceViewModel, demoPaymentEnabled: Boolean = false, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    var selectedDemoPaymentTarget by remember { mutableStateOf<FinancePortalPaymentTarget?>(null) }
    LaunchedEffect(Unit) { viewModel.refresh() }
    Surface(Modifier.fillMaxSize(), color = ParentIvory) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedButton(
                enabled = state.portalPayment?.status != "PENDING",
                onClick = {
                    if (state.selectedChild != null) {
                        selectedDemoPaymentTarget = null
                        viewModel.clearPortalDemoPayment()
                        viewModel.backToChildren()
                    } else onBack()
                }
            ) {
                Text("Back", color = ParentBrown)
            }
            Text("FAMILY CONNECTION", color = ParentMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text(if (state.selectedChild == null) "My children" else "Child details",
                color = ParentBrown, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            if (state.isCached) {
                val savedAt = state.lastSyncedAtMillis?.let {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
                } ?: "an earlier session"
                Surface(Modifier.fillMaxWidth(), color = Color(0xFFEFE8D9), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("OFFLINE COPY • SAVED ON THIS DEVICE", color = ParentBrown, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Last synced $savedAt. Child and finance records are read-only while offline.", color = ParentMuted, fontSize = 12.sp)
                    }
                }
            }
            if (state.isLoading) CircularProgressIndicator(color = ParentBrown)
            state.errorMessage?.let { Text(it, color = ParentMuted, fontSize = 13.sp) }
            if (state.selectedChild == null) {
                if (state.children.isEmpty() && !state.isLoading && state.errorMessage == null) {
                    Text(if (state.isConfigured) "No linked children are currently listed." else
                        "Your linked-child records will appear when the approved school connection is enabled.",
                        color = ParentMuted)
                }
                state.children.forEach { child ->
                    ChildSummaryCard(child = child, onClick = { viewModel.openChild(child.id) })
                }
            } else {
                val detail = state.selectedChild!!
                Text(listOf(detail.profile.firstName, detail.profile.lastName).filter(String::isNotBlank).joinToString(" "), color = ParentBrown, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(listOfNotNull(detail.profile.sectionName, detail.profile.gradeLevel, detail.profile.academicYearCode).joinToString(" • "),
                    color = ParentMuted)
                SectionTitle("Attendance")
                Text("Present: ${detail.attendance.present}  •  Late: ${detail.attendance.late}  •  Absent: ${detail.attendance.absent}",
                    color = ParentBrown)
                Text("Attendance rate: ${detail.attendance.rate?.let { "${it}%" } ?: "Not available"}", color = ParentMuted)
                SectionTitle("Grades")
                if (detail.grades.terms.isEmpty()) Text("No grade terms are available.", color = ParentMuted)
                detail.grades.terms.forEach { term ->
                    Text("${term.code} • GWA: ${term.gwa?.toString() ?: "—"}", color = ParentBrown, fontWeight = FontWeight.SemiBold)
                    term.subjects.forEach { subject -> Text("${subject.code} — ${subject.name}: ${subject.final?.toString() ?: "—"}", color = ParentMuted) }
                }
                val statement = state.selectedFinanceStatement
                if (statement != null) {
                    SectionTitle("Detailed student statement")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Assessed", color = ParentMuted, fontSize = 10.sp)
                            Text(money(statement.totalAssessed), color = ParentBrown, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Paid", color = ParentMuted, fontSize = 10.sp)
                            Text(money(statement.totalPaidConfirmed), color = Color(0xFF55755B), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Outstanding", color = ParentMuted, fontSize = 10.sp)
                            Text(money(statement.totalOutstanding), color = ParentBrown, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (statement.creditAdvance > 0.0) {
                        Text("Credit / advance: ${money(statement.creditAdvance)}", color = ParentMuted, fontSize = 12.sp)
                    }
                    Text("ASSESSMENT LINE ITEMS", color = ParentMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    if (demoPaymentEnabled) {
                        financePortalPaymentTargets(statement.items).forEach { target ->
                            Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp)) {
                                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(target.label, color = ParentBrown, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Outstanding " + money(target.balance), color = ParentMuted, fontSize = 11.sp)
                                    }
                                    androidx.compose.material3.Button(
                                        enabled = !state.isCached && !state.isPortalPaymentBusy,
                                        onClick = {
                                            viewModel.clearPortalDemoPayment()
                                            selectedDemoPaymentTarget = target
                                        }
                                    ) { Text("Pay (demo)", color = Color.White) }
                                }
                            }
                        }
                    }
                    if (statement.items.isEmpty()) Text("No assessment line items are currently listed.", color = ParentMuted, fontSize = 12.sp)
                    statement.items.forEach { item ->
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(item.name, color = ParentBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(item.academicYearCode, color = ParentMuted, fontSize = 10.sp)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Assessed ${money(item.amount)}", color = ParentMuted, fontSize = 10.sp)
                                    Text("Paid ${money(item.paid)}", color = ParentMuted, fontSize = 10.sp)
                                    Text("Due ${money(item.outstanding)}", color = ParentBrown, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    SectionTitle("Payment history & official receipts")
                    if (statement.payments.isEmpty()) Text("No payment records are currently listed.", color = ParentMuted, fontSize = 12.sp)
                    statement.payments.forEach { payment ->
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(payment.orNumber.ifBlank { "Payment record" }, color = ParentBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(money(payment.amount), color = ParentBrown, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                Text("${payment.method.replace('_', ' ')} • ${payment.status.replace('_', ' ')} • ${payment.paidAt.take(10)}",
                                    color = ParentMuted, fontSize = 10.sp)
                                payment.allocations.forEach { allocation ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(allocation.itemName, color = ParentMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                        Text(money(allocation.amount), color = ParentBrown, fontSize = 11.sp)
                                    }
                                }
                                if (payment.unallocated > 0.0) {
                                    Text("Unallocated: ${money(payment.unallocated)}", color = ParentMuted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                    Text(
                        if (demoPaymentEnabled) "QA demo payment simulation only. No real GCash or Maya transaction is processed."
                        else "Detailed statement is read-only. Payments, refunds and adjustments must use the authorized school finance process.",
                        color = ParentMuted, fontSize = 11.sp
                    )
                } else {
                    SectionTitle("School finance")
                    Text("Assessed: ${money(detail.finance.assessmentTotal)}   Paid: ${money(detail.finance.paid)}",
                        color = ParentBrown)
                    Text("Balance: ${money(detail.finance.balance)}", color = ParentBrown, fontWeight = FontWeight.Bold)
                    detail.finance.assessments.forEach { assessment ->
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(11.dp)) {
                            Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${assessment.academicYearCode ?: "Assessment"} • Balance ${money(assessment.balance)}",
                                    color = ParentBrown, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                assessment.items.forEach { item ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(item.name, color = ParentMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                        Text(money(item.amount), color = ParentBrown, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                    SectionTitle("Payment history")
                    if (detail.finance.payments.isEmpty()) Text("No payment records are currently listed.", color = ParentMuted, fontSize = 12.sp)
                    detail.finance.payments.forEach { payment ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(payment.orNumber.ifBlank { "Payment record" }, color = ParentBrown, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("${payment.method.replace('_', ' ')} • ${payment.status.replace('_', ' ')} • ${payment.paidAt.take(10)}",
                                    color = ParentMuted, fontSize = 10.sp)
                            }
                            Text(money(payment.amount), color = ParentBrown, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    state.financeStatementError?.let {
                        Text(it, color = ParentMuted, fontSize = 11.sp)
                    }
                    Text("Finance information is read-only. Payment actions are not enabled in this app workspace.",
                        color = ParentMuted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
    PortalDemoPaymentDialog(
        target = selectedDemoPaymentTarget,
        payment = state.portalPayment,
        busy = state.isPortalPaymentBusy,
        error = state.portalPaymentError,
        onDismiss = {
            if (state.portalPayment?.status != "PENDING") {
                selectedDemoPaymentTarget = null
                viewModel.clearPortalDemoPayment()
            }
        },
        onStartPayment = { amount, selectedMethod ->
            selectedDemoPaymentTarget?.let { viewModel.startPortalDemoPayment(it.assessmentId, amount, selectedMethod) }
        },
        onConfirmPayment = viewModel::confirmPortalDemoPayment
    )
}

@Composable
private fun ChildSummaryCard(child: ParentChildSummary, onClick: () -> Unit) {
    Surface(color = Color.White, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(child.fullName, color = ParentBrown, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(listOfNotNull(child.relationship.takeIf(String::isNotBlank), child.section, child.gradeLevel, child.academicYearCode).joinToString(" • "),
                color = ParentMuted, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Attendance: ${child.attendanceRate?.let { "${it}%" } ?: "—"}", color = ParentMuted, fontSize = 12.sp)
                Text("GWA: ${child.gwa?.toString() ?: "—"}", color = ParentMuted, fontSize = 12.sp)
            }
            Text("Balance: ${money(child.balance)}", color = ParentBrown, fontWeight = FontWeight.SemiBold)
            OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
                Text("View child details", color = ParentBrown)
            }
        }
    }
}

@Composable
private fun SectionTitle(value: String) {
    Text(value, color = ParentBrown, fontWeight = FontWeight.Bold, fontSize = 17.sp)
    Surface(Modifier.fillMaxWidth().height(2.dp), color = ParentGold) {}
}

private fun money(value: Double): String = "₱" + "%,.2f".format(value)
