package ph.edu.sfc.connect.ui.student

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.DateFormat
import java.util.Date
import ph.edu.sfc.connect.domain.model.StudentGradeTerm
import ph.edu.sfc.connect.domain.model.FinancePortalPaymentTarget
import ph.edu.sfc.connect.domain.model.financePortalPaymentTargets
import ph.edu.sfc.connect.ui.finance.PortalDemoPaymentDialog

private val StudentBrown = Color(0xFF3F2A20)
private val StudentMuted = Color(0xFF735541)
private val StudentIvory = Color(0xFFF8F5EF)
private val StudentGold = Color(0xFFB68D4E)

@Composable
fun StudentWorkspaceScreen(viewModel: StudentWorkspaceViewModel, demoPaymentEnabled: Boolean = false, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedDemoPaymentTarget by remember { mutableStateOf<FinancePortalPaymentTarget?>(null) }
    LaunchedEffect(Unit) { viewModel.refresh() }
    Surface(Modifier.fillMaxSize(), color = StudentIvory) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("MY SCHOOL LIFE", color = StudentMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Text("Learning hub", color = StudentBrown, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("Classes, grades, attendance and finance", color = StudentMuted, fontSize = 13.sp)
                }
                OutlinedButton(onClick = onBack) { Text("Back", color = StudentBrown) }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = viewModel::refresh, enabled = state.isConfigured && !state.isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = StudentBrown)) { Text("Refresh my records") }
            if (state.isCached) {
                val savedAt = state.lastSyncedAtMillis?.let {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
                } ?: "an earlier session"
                Surface(
                    Modifier.fillMaxWidth(),
                    color = Color(0xFFEFE8D9),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("OFFLINE COPY • SAVED ON THIS DEVICE", color = StudentBrown, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Last synced $savedAt. Reconnect to refresh your records.", color = StudentMuted, fontSize = 12.sp)
                    }
                }
            }
            if (state.isLoading) CircularProgressIndicator(color = StudentGold)
            state.errorMessage?.let {
                Surface(Modifier.fillMaxWidth().padding(top = 10.dp), color = Color(0xFFFFF4E2), shape = RoundedCornerShape(12.dp)) {
                    Text(it, Modifier.padding(13.dp), color = StudentBrown, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }
            LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.profile?.let { profile ->
                    item {
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(15.dp)) {
                            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("${profile.firstName} ${profile.lastName}", color = StudentBrown, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Text(listOfNotNull(profile.gradeLevel, profile.sectionName, profile.academicYearCode).joinToString(" • ").ifBlank { "No current enrollment details" }, color = StudentMuted, fontSize = 13.sp)
                                profile.campusName?.let { Text(it, color = StudentMuted, fontSize = 12.sp) }
                            }
                        }
                    }
                }
                state.attendance?.let { attendance ->
                    item {
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(15.dp)) {
                            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("ATTENDANCE • ${attendance.month}", color = StudentBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(attendance.rate?.let { "${it}% attendance rate" } ?: "No attendance rate available", color = StudentBrown, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Text("Present ${attendance.present}  •  Late ${attendance.late}  •  Absent ${attendance.absent}  •  Excused ${attendance.excused}", color = StudentMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }
                state.schedule?.let { schedule ->
                    item {
                        Text("MY CLASSES ${schedule.termCode?.let { "• $it" } ?: ""}", color = StudentBrown, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    if (schedule.rows.isEmpty()) item {
                        Text("No class schedule has been published for your current enrollment.", color = StudentMuted, fontSize = 13.sp)
                    }
                    items(schedule.rows) { row ->
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(row.subject, color = StudentBrown, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                Text("${row.code} • ${row.facultyName ?: "Faculty not listed"}", color = StudentMuted, fontSize = 12.sp)
                                row.entries.forEach { entry ->
                                    Text("${entry.day} • ${entry.start}–${entry.end}${entry.room?.let { " • $it" } ?: ""}", color = StudentMuted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                state.financeStatement?.let { statement ->
                    item {
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(15.dp)) {
                            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("SCHOOL FINANCE • DETAILED STATEMENT", color = StudentBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 0.7.sp)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Assessed", color = StudentMuted, fontSize = 10.sp)
                                        Text(money(statement.totalAssessed), color = StudentBrown, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text("Paid", color = StudentMuted, fontSize = 10.sp)
                                        Text(money(statement.totalPaidConfirmed), color = Color(0xFF55755B), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text("Outstanding", color = StudentMuted, fontSize = 10.sp)
                                        Text(money(statement.totalOutstanding), color = StudentBrown, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (statement.creditAdvance > 0.0) {
                                    Text("Credit / advance: ${money(statement.creditAdvance)}", color = StudentMuted, fontSize = 11.sp)
                                }
                                Text("Assessment items: ${statement.items.size} • Payment records: ${statement.payments.size}",
                                    color = StudentMuted, fontSize = 11.sp)
                                Text(
                                    if (demoPaymentEnabled) "QA demo payment simulation only. No real GCash or Maya transaction is processed."
                                    else "Finance records are read-only. Payment actions are completed through the authorized school finance office.",
                                    color = StudentMuted, fontSize = 11.sp, lineHeight = 16.sp
                                )
                            }
                        }
                    }
                    if (demoPaymentEnabled) {
                        financePortalPaymentTargets(statement.items).forEach { target ->
                            item {
                                Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp)) {
                                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(target.label, color = StudentBrown, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            Text("Outstanding " + money(target.balance), color = StudentMuted, fontSize = 11.sp)
                                        }
                                        Button(
                                            enabled = !state.isCached && !state.isPortalPaymentBusy,
                                            onClick = {
                                                viewModel.clearPortalDemoPayment()
                                                selectedDemoPaymentTarget = target
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = StudentBrown)
                                        ) { Text("Pay (demo)") }
                                    }
                                }
                            }
                        }
                    }
                    if (statement.items.isNotEmpty()) {
                        item { Text("ASSESSMENT LINE ITEMS", color = StudentBrown, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        items(statement.items) { item ->
                            Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(item.name, color = StudentBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(item.academicYearCode, color = StudentMuted, fontSize = 10.sp)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Assessed ${money(item.amount)}", color = StudentMuted, fontSize = 10.sp)
                                        Text("Paid ${money(item.paid)}", color = StudentMuted, fontSize = 10.sp)
                                        Text("Due ${money(item.outstanding)}", color = StudentBrown, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    item { Text("PAYMENT HISTORY & RECEIPTS", color = StudentBrown, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    if (statement.payments.isEmpty()) item { Text("No payment records are currently listed.", color = StudentMuted, fontSize = 12.sp) }
                    items(statement.payments) { payment ->
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(payment.orNumber.ifBlank { "Payment record" }, color = StudentBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(money(payment.amount), color = StudentBrown, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                Text("${payment.method.replace('_', ' ')} • ${payment.status.replace('_', ' ')} • ${payment.paidAt.take(10)}",
                                    color = StudentMuted, fontSize = 10.sp)
                                payment.allocations.forEach { allocation ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(allocation.itemName, color = StudentMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                        Text(money(allocation.amount), color = StudentBrown, fontSize = 11.sp)
                                    }
                                }
                                if (payment.unallocated > 0.0) {
                                    Text("Unallocated: ${money(payment.unallocated)}", color = StudentMuted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                } ?: state.finance?.let { finance ->
                    item {
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(15.dp)) {
                            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("SCHOOL FINANCE", color = StudentBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 0.8.sp)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Assessed", color = StudentMuted, fontSize = 10.sp)
                                        Text(money(finance.assessmentTotal), color = StudentBrown, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text("Paid", color = StudentMuted, fontSize = 10.sp)
                                        Text(money(finance.paid), color = Color(0xFF55755B), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text("Balance", color = StudentMuted, fontSize = 10.sp)
                                        Text(money(finance.balance), color = StudentBrown, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                finance.assessments.forEach { assessment ->
                                    Surface(Modifier.fillMaxWidth(), color = Color(0xFFF8F5EF), shape = RoundedCornerShape(11.dp)) {
                                        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(assessment.academicYearCode, color = StudentBrown, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            Text("Assessment " + money(assessment.total) + " • Paid " + money(assessment.paid) + " • Balance " + money(assessment.balance),
                                                color = StudentMuted, fontSize = 11.sp)
                                            assessment.items.forEach { item ->
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text(item.name, color = StudentMuted, fontSize = 11.sp)
                                                    Text(money(item.amount), color = StudentBrown, fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                                Text("Finance information is read-only in SFC Connect. Payment actions are not enabled here.",
                                    color = StudentMuted, fontSize = 11.sp, lineHeight = 16.sp)
                            }
                        }
                    }
                    finance.payments.takeIf { it.isNotEmpty() }?.let { payments ->
                        item { Text("PAYMENT HISTORY", color = StudentBrown, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        items(payments) { payment ->
                            Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp)) {
                                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(payment.orNumber.ifBlank { "Payment record" }, color = StudentBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(payment.method + " • " + payment.status + " • " + payment.paidAt.take(10), color = StudentMuted, fontSize = 10.sp)
                                        payment.note?.takeIf { it.isNotBlank() }?.let { Text(it, color = StudentMuted, fontSize = 10.sp) }
                                    }
                                    Text(money(payment.amount), color = StudentBrown, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
                state.financeStatementError?.let { message ->
                    item { Text(message, color = StudentMuted, fontSize = 11.sp, lineHeight = 16.sp) }
                }
                state.grades?.let { grades ->
                    item { Text("MY GRADES", color = StudentBrown, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    if (grades.terms.isEmpty()) item {
                        Text("No published grade records are available yet.", color = StudentMuted, fontSize = 13.sp)
                    }
                    items(grades.terms) { term -> GradeTermCard(term) }
                }
                state.attendance?.recent?.takeIf { it.isNotEmpty() }?.let { records ->
                    item { Text("RECENT ATTENDANCE", color = StudentBrown, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    items(records) { record ->
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp)) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(record.subject ?: "Class attendance", color = StudentBrown, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(record.date, color = StudentMuted, fontSize = 11.sp)
                                }
                                Text(record.status, color = StudentBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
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
private fun GradeTermCard(term: StudentGradeTerm) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${term.code} • ${term.academicYearCode}", color = StudentBrown, fontWeight = FontWeight.Bold)
                Text(term.gwa?.toString() ?: "—", color = StudentBrown, fontWeight = FontWeight.Bold)
            }
            term.subjects.forEach { subject ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(subject.name, color = StudentBrown, fontSize = 13.sp)
                        Text(subject.code, color = StudentMuted, fontSize = 11.sp)
                    }
                    Text(subject.final?.toString() ?: "Pending", color = StudentBrown, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}


private fun money(amount: Double): String = "₱" + "%,.2f".format(java.util.Locale.US, amount)
