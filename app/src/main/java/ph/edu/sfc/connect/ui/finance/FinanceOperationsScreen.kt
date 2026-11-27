package ph.edu.sfc.connect.ui.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import ph.edu.sfc.connect.domain.model.*

private val OpsBrown = Color(0xFF3F2A20)
private val OpsMuted = Color(0xFF806E62)
private val OpsGold = Color(0xFFB68D4E)
private val OpsIvory = Color(0xFFF8F5EF)
private enum class OpsTab { FEES, ASSESSMENTS, PAYMENTS }
private enum class OpsPaymentAction { CONFIRM, REFUND, VOID }

@Composable
fun FinanceOperationsScreen(viewModel: FinanceOperationsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(OpsTab.FEES) }
    var feeDialog by remember { mutableStateOf(false) }
    var editingFee by remember { mutableStateOf<FinanceFeeItem?>(null) }
    var paymentDialog by remember { mutableStateOf(false) }
    var assessmentDialog by remember { mutableStateOf(false) }
    var bulkAssessmentDialog by remember { mutableStateOf(false) }
    var statementDialog by remember { mutableStateOf(false) }
    var reviewInput by remember { mutableStateOf<FinancePaymentInput?>(null) }
    var reviewStudentName by remember { mutableStateOf("") }
    var confirmPayment by remember { mutableStateOf(false) }
    var receipt by remember { mutableStateOf<FinanceRecordedReceipt?>(null) }
    var actionPayment by remember { mutableStateOf<FinancePaymentRecord?>(null) }
    var action by remember { mutableStateOf<OpsPaymentAction?>(null) }

    LaunchedEffect(viewModel) { viewModel.refresh() }

    Column(Modifier.fillMaxSize().background(OpsIvory).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("FINANCE OFFICE", color = OpsMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                Text("Finance control desk", color = OpsBrown, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("Fee catalogue and official receipt operations", color = OpsMuted, fontSize = 11.sp)
            }
            TextButton(onClick = onBack) { Text("Back", color = OpsBrown) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = tab == OpsTab.FEES, onClick = { tab = OpsTab.FEES }, label = { Text("Fee items") })
            FilterChip(selected = tab == OpsTab.ASSESSMENTS, onClick = { tab = OpsTab.ASSESSMENTS }, label = { Text("Assessments") })
            FilterChip(selected = tab == OpsTab.PAYMENTS, onClick = { tab = OpsTab.PAYMENTS }, label = { Text("Payments & receipts") })
        }
        state.error?.let { message ->
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0E8))) {
                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                    Text(message, color = OpsBrown, fontSize = 11.sp)
                    TextButton(onClick = viewModel::clearFeedback) { Text("Dismiss", color = OpsBrown) }
                }
            }
        }
        state.message?.let { Text(it, color = Color(0xFF225C35), fontSize = 11.sp) }
        if (state.loading || state.saving) LinearProgressIndicator(Modifier.fillMaxWidth(), color = OpsGold)

        when (tab) {
            OpsTab.FEES -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("CAMPUS FEE CATALOGUE", color = OpsMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("${state.fees.size} fee items", color = OpsBrown, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = { editingFee = null; feeDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = OpsBrown)) { Text("New fee item") }
                }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.fees.isEmpty() && !state.loading) item { OpsEmpty("No fee items are configured for this campus.") }
                    items(state.fees, key = { it.id }) { fee ->
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(15.dp)) {
                            Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(fee.name, color = OpsBrown, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(listOf(fee.category, fee.gradeLevel ?: "All grade levels", if (fee.active) "Active" else "Inactive").joinToString(" · "), color = OpsMuted, fontSize = 10.sp)
                                    Text(NumberFormat.getCurrencyInstance(Locale("en", "PH")).format(fee.amount), color = OpsBrown, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                TextButton(onClick = { editingFee = fee; feeDialog = true }) { Text("Edit", color = OpsBrown) }
                            }
                        }
                    }
                }
            }
            OpsTab.ASSESSMENTS -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ASSESSMENT GENERATION", color = OpsMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("Charge learners for an academic year", color = OpsBrown, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(state.academicYears.firstOrNull { it.id == state.activeAcademicYearId }?.code ?: "No year", color = OpsBrown, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(15.dp)) {
                    Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Single-student assessment", color = OpsBrown, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Select one learner, the academic year and the active fee items. Review the amount before creating the assessment.", color = OpsMuted, fontSize = 11.sp)
                        Button(enabled = !state.saving && state.academicYears.isNotEmpty() && state.fees.any { it.active }, onClick = {
                            viewModel.clearFeedback(); assessmentDialog = true
                        }, colors = ButtonDefaults.buttonColors(containerColor = OpsBrown)) { Text("Create student assessment") }
                    }
                }
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(15.dp)) {
                    Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Bulk assessment", color = OpsBrown, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Preview an entire section or grade level. Existing assessments are skipped, and the server creates eligible assessments in one transaction.", color = OpsMuted, fontSize = 11.sp)
                        Button(enabled = !state.saving && state.academicYears.isNotEmpty() && state.fees.any { it.active }, onClick = {
                            viewModel.clearFeedback(); viewModel.clearBulkAssessmentPreview(); bulkAssessmentDialog = true
                        }, colors = ButtonDefaults.buttonColors(containerColor = OpsBrown)) { Text("Set up bulk assessment") }
                    }
                }
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(15.dp)) {
                    Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Student account statement", color = OpsBrown, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Open a read-only account ledger with fee lines, confirmed allocations, outstanding balances, official receipts and credit advances.", color = OpsMuted, fontSize = 11.sp)
                        Button(enabled = !state.saving, onClick = {
                            viewModel.clearFeedback()
                            viewModel.clearStudentStatement()
                            statementDialog = true
                        }, colors = ButtonDefaults.buttonColors(containerColor = OpsBrown)) { Text("View student statement") }
                    }
                }
                if (state.academicYears.isEmpty() && !state.loading) OpsEmpty("No academic years are available for this campus. Configure one before creating assessments.")
                if (!state.loadingSections && state.sections.isEmpty() && state.academicYears.isNotEmpty()) {
                    Text("No sections were returned for the selected academic year. Bulk scope options will be unavailable until sections exist.", color = OpsMuted, fontSize = 10.sp)
                }
            }
            OpsTab.PAYMENTS -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("OFFICIAL RECEIPTS", color = OpsMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("${state.payments.size} payment records", color = OpsBrown, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = { viewModel.clearFeedback(); paymentDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = OpsBrown)) { Text("Record payment") }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf("ALL", "PENDING", "CONFIRMED", "REFUNDED", "VOIDED").forEach { status ->
                        FilterChip(selected = state.paymentStatus == status, onClick = { viewModel.selectPaymentStatus(status) },
                            label = { Text(status.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 9.sp) })
                    }
                }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.payments.isEmpty() && !state.loading) item { OpsEmpty("No payment records match this filter.") }
                    items(state.payments, key = { it.id }) { payment ->
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(15.dp)) {
                            Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("OR ${payment.orNumber}", color = OpsBrown, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(payment.studentName, color = OpsMuted, fontSize = 11.sp)
                                    }
                                    Text(NumberFormat.getCurrencyInstance(Locale("en", "PH")).format(payment.amount), color = OpsBrown, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Text("${payment.status} · ${payment.method.replace('_', ' ')} · ${payment.paidAt}", color = OpsMuted, fontSize = 10.sp)
                                payment.reference?.takeIf(String::isNotBlank)?.let { Text("Reference: $it", color = OpsMuted, fontSize = 10.sp) }
                                if (payment.status == "VOIDED" && !payment.voidReason.isNullOrBlank()) Text("Void reason: ${payment.voidReason}", color = Color(0xFF9A3B31), fontSize = 10.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    when (payment.status) {
                                        "PENDING" -> Button(enabled = !state.saving, onClick = { actionPayment = payment; action = OpsPaymentAction.CONFIRM }, colors = ButtonDefaults.buttonColors(containerColor = OpsBrown)) { Text("Confirm receipt", fontSize = 10.sp) }
                                        "CONFIRMED" -> {
                                            OutlinedButton(enabled = !state.saving, onClick = { actionPayment = payment; action = OpsPaymentAction.REFUND }) { Text("Refund", fontSize = 10.sp) }
                                            OutlinedButton(enabled = !state.saving, onClick = { actionPayment = payment; action = OpsPaymentAction.VOID }) { Text("Void OR", fontSize = 10.sp) }
                                        }
                                        "REFUNDED" -> Text("Refund recorded", color = OpsMuted, fontSize = 10.sp)
                                        "VOIDED" -> Text("Voided · retained for audit", color = OpsMuted, fontSize = 10.sp)
                                    }
                                }
                                if (payment.allocations.isNotEmpty()) {
                                    Text("Applied: " + payment.allocations.joinToString(" · ") { "${it.itemName} ${NumberFormat.getCurrencyInstance(Locale("en", "PH")).format(it.amount)}" }, color = OpsMuted, fontSize = 9.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (feeDialog) {
        val id = editingFee?.id
        FeeItemEditorDialog(editingFee, state.saving, onDismiss = { if (!state.saving) feeDialog = false }) { input ->
            scope.launch { if (viewModel.saveFeeItem(id, input)) feeDialog = false }
        }
    }
    if (assessmentDialog) {
        FinanceAssessmentEntryDialog(state, viewModel,
            onDismiss = { if (!state.saving) assessmentDialog = false },
            onCompleted = { assessmentDialog = false })
    }
    if (bulkAssessmentDialog) {
        FinanceBulkAssessmentDialog(state, viewModel,
            onDismiss = { if (!state.saving) bulkAssessmentDialog = false },
            onCompleted = { bulkAssessmentDialog = false })
    }
    if (statementDialog) {
        FinanceStudentStatementDialog(state, viewModel, onDismiss = {
            viewModel.clearStudentStatement()
            statementDialog = false
        })
    }
    if (paymentDialog) {
        FinancePaymentEntryDialog(state, viewModel, state.saving, onDismiss = { if (!state.saving) paymentDialog = false }) { input, studentName ->
            reviewInput = input
            reviewStudentName = studentName
            paymentDialog = false
            confirmPayment = true
        }
    }
    if (confirmPayment && reviewInput != null) {
        val input = reviewInput!!
        AlertDialog(
            onDismissRequest = { if (!state.saving) confirmPayment = false },
            title = { Text("Confirm payment and issue OR") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${reviewStudentName} · ${NumberFormat.getCurrencyInstance(Locale("en", "PH")).format(input.amount)}")
                    Text("Method: ${input.method.replace('_', ' ')}")
                    Text("This immediately records a CONFIRMED payment and generates the next campus OR number. Continue only after the school has actually received the funds.", color = OpsMuted, fontSize = 11.sp)
                    if (input.allowOverpayment) Text("Marked as an advance; unapplied funds become account credit.", color = OpsBrown, fontSize = 10.sp)
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp) }
                }
            },
            confirmButton = {
                Button(enabled = !state.saving, onClick = {
                    scope.launch {
                        val saved = viewModel.recordPayment(input)
                        if (saved != null) {
                            receipt = saved
                            confirmPayment = false
                            reviewInput = null
                        }
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = OpsBrown)) { Text(if (state.saving) "Recording…" else "Confirm and issue OR") }
            },
            dismissButton = { TextButton(onClick = { confirmPayment = false }) { Text("Cancel") } }
        )
    }
    if (actionPayment != null && action != null) {
        FinancePaymentActionDialog(actionPayment!!, action!!, state.saving, state.error,
            onDismiss = { if (!state.saving) { actionPayment = null; action = null } }) { note ->
            val paymentId = actionPayment!!.id
            scope.launch {
                val success = when (action!!) {
                    OpsPaymentAction.CONFIRM -> viewModel.confirmPayment(paymentId)
                    OpsPaymentAction.REFUND -> viewModel.refundPayment(paymentId, note)
                    OpsPaymentAction.VOID -> viewModel.voidPayment(paymentId, note)
                }
                if (success) { actionPayment = null; action = null }
            }
        }
    }
    receipt?.let { saved ->
        AlertDialog(
            onDismissRequest = { receipt = null },
            title = { Text("Official receipt issued") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("OR ${saved.orNumber}", color = OpsBrown, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Received from: $reviewStudentName", fontSize = 12.sp)
                    Text("Amount: ${NumberFormat.getCurrencyInstance(Locale("en", "PH")).format(saved.amount)} · ${saved.method.replace('_', ' ')}")
                    Text("Status: ${saved.status}", color = OpsMuted, fontSize = 10.sp)
                    if (saved.allocations.isNotEmpty()) {
                        HorizontalDivider()
                        saved.allocations.forEach { line ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(line.itemName, fontSize = 10.sp, modifier = Modifier.weight(1f))
                                Text(NumberFormat.getCurrencyInstance(Locale("en", "PH")).format(line.amount), fontSize = 10.sp)
                            }
                        }
                    }
                    if (saved.unallocated > 0.005) Text("Credit / advance: ${NumberFormat.getCurrencyInstance(Locale("en", "PH")).format(saved.unallocated)}", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            },
            confirmButton = { Button(onClick = { receipt = null }) { Text("Done") } }
        )
    }
}

@Composable
private fun FeeItemEditorDialog(item: FinanceFeeItem?, saving: Boolean, onDismiss: () -> Unit, onSave: (FinanceFeeItemInput) -> Unit) {
    var name by remember(item?.id) { mutableStateOf(item?.name.orEmpty()) }
    var amount by remember(item?.id) { mutableStateOf(item?.amount?.toString().orEmpty()) }
    var category by remember(item?.id) { mutableStateOf(item?.category ?: "TUITION") }
    var gradeLevel by remember(item?.id) { mutableStateOf(item?.gradeLevel.orEmpty()) }
    var active by remember(item?.id) { mutableStateOf(item?.active ?: true) }
    var menu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (item == null) "Create fee item" else "Edit fee item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Fee name") }, singleLine = true)
                OutlinedTextField(amount, { amount = it }, label = { Text("Amount (PHP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                Box {
                    OutlinedButton(onClick = { menu = true }) { Text("Category: $category") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        listOf("TUITION", "MISC", "LAB", "OTHER").forEach { value ->
                            DropdownMenuItem(text = { Text(value) }, onClick = { category = value; menu = false })
                        }
                    }
                }
                OutlinedTextField(gradeLevel, { gradeLevel = it }, label = { Text("Grade level (blank = all)") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(active, { active = it })
                    Text("Active for new assessments", fontSize = 12.sp)
                }
                Text("Existing assessments keep their snapshotted amounts.", color = OpsMuted, fontSize = 10.sp)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp) }
            }
        },
        confirmButton = {
            Button(enabled = !saving, onClick = {
                val numeric = amount.toDoubleOrNull()
                when {
                    name.isBlank() -> error = "Enter a fee name."
                    numeric == null || !numeric.isFinite() || numeric < 0.0 || numeric > 10_000_000.0 -> error = "Enter an amount from 0 to 10,000,000."
                    else -> { error = null; onSave(FinanceFeeItemInput(name.trim(), numeric, category, gradeLevel.trim().takeIf(String::isNotEmpty), active)) }
                }
            }, colors = ButtonDefaults.buttonColors(containerColor = OpsBrown)) { Text("Save fee item") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") } }
    )
}

@Composable
private fun FinancePaymentEntryDialog(state: FinanceOperationsUiState, viewModel: FinanceOperationsViewModel, saving: Boolean, onDismiss: () -> Unit, onReview: (FinancePaymentInput, String) -> Unit) {
    var studentQuery by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }
    var assessmentId by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("CASH") }
    var reference by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var allowOverpayment by remember { mutableStateOf(false) }
    var studentMenu by remember { mutableStateOf(false) }
    var assessmentMenu by remember { mutableStateOf(false) }
    var methodMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val selectedStudent = state.students.firstOrNull { it.id == studentId }
    val selectedAssessment = state.assessments.firstOrNull { it.id == assessmentId }
    val outstanding = selectedAssessment?.outstanding ?: state.assessments.sumOf { it.outstanding }
    val numeric = amount.toDoubleOrNull()
    val overBalance = numeric != null && numeric > outstanding + 0.005
    val money = remember { NumberFormat.getCurrencyInstance(Locale("en", "PH")) }

    LaunchedEffect(studentId) {
        assessmentId = ""
        if (studentId.isNotBlank()) viewModel.loadAssessments(studentId)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record payment") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 540.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = studentQuery,
                        onValueChange = { studentQuery = it },
                        label = { Text("Search by learner name or LRN") },
                        singleLine = true,
                        enabled = !saving && !state.loadingStudents,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        enabled = !saving && !state.loadingStudents,
                        onClick = { viewModel.searchStudents(studentQuery) }
                    ) { Text(if (state.loadingStudents) "…" else "Search") }
                }
                Text(
                    if (state.loadingStudents) "Searching campus directory…" else "Showing up to 100 campus matches. Search to find older learners.",
                    color = OpsMuted,
                    fontSize = 9.sp
                )
                Box {
                    OutlinedButton(onClick = { studentMenu = true }, enabled = !saving && !state.loadingStudents, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedStudent?.let { it.displayName + (it.lrn?.let { lrn -> " · $lrn" } ?: "") } ?: "Select student")
                    }
                    DropdownMenu(expanded = studentMenu, onDismissRequest = { studentMenu = false }) {
                        if (state.students.isEmpty()) {
                            DropdownMenuItem(text = { Text("No matching learners. Search again.") }, onClick = { studentMenu = false }, enabled = false)
                        }
                        state.students.forEach { student ->
                            DropdownMenuItem(text = { Text(student.displayName + (student.lrn?.let { " · $it" } ?: "")) }, onClick = {
                                studentId = student.id; studentMenu = false; assessmentId = ""; amount = ""; allowOverpayment = false
                            })
                        }
                    }
                }
                Box {
                    OutlinedButton(onClick = { assessmentMenu = true }, enabled = studentId.isNotBlank() && !state.loadingAssessments && !saving, modifier = Modifier.fillMaxWidth()) {
                        Text(when {
                            state.loadingAssessments -> "Loading fee charges…"
                            selectedAssessment != null -> "SY ${selectedAssessment.academicYearCode ?: "—"} · due ${money.format(selectedAssessment.outstanding)}"
                            else -> "Fee charge (optional)"
                        })
                    }
                    DropdownMenu(expanded = assessmentMenu, onDismissRequest = { assessmentMenu = false }) {
                        DropdownMenuItem(text = { Text("Unlinked · all outstanding fees") }, onClick = { assessmentId = ""; assessmentMenu = false })
                        state.assessments.forEach { assessment ->
                            DropdownMenuItem(text = { Text("SY ${assessment.academicYearCode ?: "—"} · due ${money.format(assessment.outstanding)}") }, onClick = {
                                assessmentId = assessment.id; amount = assessment.outstanding.toString(); assessmentMenu = false; allowOverpayment = false
                            })
                        }
                    }
                }
                OutlinedTextField(amount, { amount = it; if ((it.toDoubleOrNull() ?: 0.0) <= outstanding) allowOverpayment = false },
                    label = { Text("Amount (PHP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                Box {
                    OutlinedButton(onClick = { methodMenu = true }) { Text("Method: ${method.replace('_', ' ')}") }
                    DropdownMenu(expanded = methodMenu, onDismissRequest = { methodMenu = false }) {
                        listOf("CASH", "GCASH", "MAYA", "BANK_TRANSFER").forEach { value ->
                            DropdownMenuItem(text = { Text(value.replace('_', ' ')) }, onClick = { method = value; methodMenu = false })
                        }
                    }
                }
                OutlinedTextField(reference, { reference = it }, label = { Text("Reference (optional)") }, singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, minLines = 2)
                if (overBalance) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5E6))) {
                        Row(Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.Top) {
                            Checkbox(allowOverpayment, { allowOverpayment = it })
                            Column(Modifier.padding(top = 8.dp)) {
                                Text("Record as an advance", color = OpsBrown, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Amount exceeds current outstanding balance (${money.format(outstanding)}). Excess becomes account credit.", color = OpsMuted, fontSize = 10.sp)
                            }
                        }
                    }
                }
                if (state.loadingAssessments) Text("Loading the student's fee charges…", color = OpsMuted, fontSize = 10.sp)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp) }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp) }
            }
        },
        confirmButton = {
            Button(enabled = !saving && !state.loadingAssessments, onClick = {
                when {
                    selectedStudent == null -> error = "Select a student."
                    numeric == null || !numeric.isFinite() || numeric <= 0.0 || numeric > 10_000_000.0 -> error = "Enter an amount greater than zero and no more than 10,000,000."
                    overBalance && !allowOverpayment -> error = "The amount exceeds the balance. Mark it as an advance only when intended."
                    else -> {
                        error = null
                        onReview(FinancePaymentInput(studentId, assessmentId.takeIf(String::isNotBlank), numeric, method,
                            reference.trim().takeIf(String::isNotEmpty), note.trim().takeIf(String::isNotEmpty), allowOverpayment), selectedStudent.displayName)
                    }
                }
            }, colors = ButtonDefaults.buttonColors(containerColor = OpsBrown)) { Text("Review payment") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") } }
    )
}

@Composable
private fun FinancePaymentActionDialog(payment: FinancePaymentRecord, action: OpsPaymentAction, saving: Boolean, error: String?, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var reason by remember(payment.id, action) { mutableStateOf("") }
    val requiresReason = action != OpsPaymentAction.CONFIRM
    val title = when (action) {
        OpsPaymentAction.CONFIRM -> "Confirm pending payment"
        OpsPaymentAction.REFUND -> "Record refund"
        OpsPaymentAction.VOID -> "Void official receipt"
    }
    val explanation = when (action) {
        OpsPaymentAction.CONFIRM -> "This confirms the pending payment and allocates it against outstanding fee items."
        OpsPaymentAction.REFUND -> "This changes the payment to REFUNDED and restores the amount to the outstanding balance. Enter an official refund note."
        OpsPaymentAction.VOID -> "This voids OR ${payment.orNumber}. The number is retained for audit and never reused. Enter the reason."
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("${payment.studentName} · OR ${payment.orNumber} · ${NumberFormat.getCurrencyInstance(Locale("en", "PH")).format(payment.amount)}")
                Text(explanation, color = OpsMuted, fontSize = 10.sp)
                if (requiresReason) OutlinedTextField(reason, { reason = it.take(300) }, label = { Text(if (action == OpsPaymentAction.REFUND) "Refund note (required)" else "Void reason (required)") }, minLines = 2, enabled = !saving)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp) }
            }
        },
        confirmButton = {
            Button(enabled = !saving && (!requiresReason || reason.isNotBlank()), onClick = { onConfirm(reason.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = if (action == OpsPaymentAction.VOID) Color(0xFF8C3028) else OpsBrown)) { Text("Confirm") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") } }
    )
}

@Composable
private fun OpsEmpty(message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Text(message, Modifier.fillMaxWidth().padding(18.dp), color = OpsMuted, fontSize = 12.sp)
    }
}
