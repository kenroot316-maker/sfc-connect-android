package ph.edu.sfc.connect.ui.excuses

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import ph.edu.sfc.connect.data.remote.excuses.ExcuseLetterDto
import ph.edu.sfc.connect.domain.model.ParentChildSummary

private val ExcuseInk = Color(0xFF3F2A20)
private val ExcuseMuted = Color(0xFF735541)
private val ExcusePaper = Color(0xFFF8F5EF)
private val ExcuseGold = Color(0xFFB68D4E)
private val ExcuseBorder = Color(0xFFE8DED2)

@Composable
fun ExcusesScreen(viewModel: ExcusesViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSubmitConfirmation by remember { mutableStateOf(false) }
    var decisionTarget by remember { mutableStateOf<ExcuseLetterDto?>(null) }
    var decisionStatus by remember { mutableStateOf("APPROVED") }
    var decisionNote by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { viewModel.refresh() }

    Surface(Modifier.fillMaxSize(), color = ExcusePaper) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (state.isParent) "FAMILY SERVICES" else "STUDENT SERVICES", color = ExcuseMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Text(if (state.isParent) "Excuse letters" else "Excuse review", color = ExcuseInk, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(if (state.isParent) "Submit and track absence explanations" else "Review absence explanations for your campus", color = ExcuseMuted, fontSize = 12.sp)
                }
                OutlinedButton(onClick = onBack) { Text("Back", color = ExcuseInk) }
            }
            Spacer(Modifier.height(10.dp))
            state.summary?.let { summary ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    MetricTile("Pending", summary.pending, Modifier.weight(1f))
                    MetricTile("Approved", summary.approved, Modifier.weight(1f))
                    MetricTile("Rejected", summary.rejected, Modifier.weight(1f))
                }
            }
            state.errorMessage?.let { Notice(it, false) }
            state.successMessage?.let { Notice(it, true) }

            if (state.isParent) {
                ParentExcuseForm(
                    children = state.children,
                    selectedChildId = state.selectedChildId,
                    date = state.date,
                    reason = state.reason,
                    enabled = !state.isSubmitting && !state.isLoading,
                    onSelectChild = viewModel::selectChild,
                    onDate = viewModel::setDate,
                    onReason = viewModel::setReason,
                    onSubmit = { showSubmitConfirmation = true }
                )
                Spacer(Modifier.height(12.dp))
                Text("SUBMISSION HISTORY", color = ExcuseMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("PENDING REVIEW", color = ExcuseMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                    TextButton(onClick = viewModel::refresh, enabled = !state.isLoading && !state.isDeciding) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, tint = ExcuseInk)
                        Text(" Refresh", color = ExcuseInk)
                    }
                }
            }

            if (state.isLoading) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ExcuseGold)
                }
            } else if (state.letters.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = ExcuseGold)
                        Text(if (state.isParent) "No excuse letters yet" else "No pending letters", color = ExcuseInk, fontWeight = FontWeight.SemiBold)
                        Text(if (state.isParent) "Submitted requests and school decisions will appear here." else "Your review queue is clear.", color = ExcuseMuted, fontSize = 12.sp)
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(state.letters, key = { it.id }) { letter ->
                        ExcuseLetterCard(
                            letter = letter,
                            canReview = state.isReviewer,
                            actionEnabled = !state.isDeciding,
                            onDecision = { status ->
                                decisionTarget = letter
                                decisionStatus = status
                                decisionNote = ""
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSubmitConfirmation) {
        AlertDialog(
            onDismissRequest = { showSubmitConfirmation = false },
            title = { Text("Submit excuse letter?", color = ExcuseInk, fontWeight = FontWeight.Bold) },
            text = { Text("This will send the selected learner's absence date and explanation to the school for review. The letter will be recorded as pending.", color = ExcuseMuted) },
            confirmButton = {
                TextButton(onClick = { showSubmitConfirmation = false; viewModel.submit() }) {
                    Text("Submit letter", color = ExcuseInk, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showSubmitConfirmation = false }) { Text("Cancel", color = ExcuseMuted) } }
        )
    }

    decisionTarget?.let { letter ->
        AlertDialog(
            onDismissRequest = { decisionTarget = null },
            title = { Text(if (decisionStatus == "APPROVED") "Approve excuse letter?" else "Reject excuse letter?", color = ExcuseInk, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(letter.studentName + " • " + letter.date, color = ExcuseMuted)
                    Text(letter.reason, color = ExcuseInk, fontSize = 13.sp)
                    OutlinedTextField(
                        value = decisionNote,
                        onValueChange = { decisionNote = it.take(1000) },
                        label = { Text("Decision note (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4
                    )
                    if (decisionStatus == "APPROVED") {
                        Text("Approval will update matching attendance rows to EXCUSED in the school system.", color = ExcuseMuted, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isDeciding,
                    onClick = {
                        val id = letter.id
                        decisionTarget = null
                        viewModel.decide(id, decisionStatus, decisionNote)
                    }
                ) { Text(if (decisionStatus == "APPROVED") "Approve" else "Reject", color = if (decisionStatus == "APPROVED") Color(0xFF55755B) else Color(0xFF9E473B), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { decisionTarget = null }) { Text("Cancel", color = ExcuseMuted) } }
        )
    }
}

@Composable
private fun ParentExcuseForm(
    children: List<ParentChildSummary>,
    selectedChildId: String?,
    date: String,
    reason: String,
    enabled: Boolean,
    onSelectChild: (String) -> Unit,
    onDate: (String) -> Unit,
    onReason: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val context = LocalContext.current
    var childMenuExpanded by remember { mutableStateOf(false) }
    val selected = children.firstOrNull { it.id == selectedChildId }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, ExcuseBorder)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("NEW EXCUSE LETTER", color = ExcuseInk, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Box {
                OutlinedButton(onClick = { childMenuExpanded = true }, enabled = enabled && children.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                    Text(selected?.fullName ?: "Select linked child", color = ExcuseInk)
                }
                DropdownMenu(expanded = childMenuExpanded, onDismissRequest = { childMenuExpanded = false }) {
                    children.forEach { child ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(child.fullName, color = ExcuseInk, fontWeight = FontWeight.SemiBold)
                                    Text(listOfNotNull(child.section, child.gradeLevel).joinToString(" • "), color = ExcuseMuted, fontSize = 10.sp)
                                }
                            },
                            onClick = { childMenuExpanded = false; onSelectChild(child.id) }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = date,
                onValueChange = {},
                readOnly = true,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Absence date") },
                trailingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = ExcuseGold) }
            )
            Box(Modifier.fillMaxWidth().height(1.dp).padding(horizontal = 1.dp).clickable { }) {}
            OutlinedButton(
                onClick = {
                    val parsed = runCatching { LocalDate.parse(date) }.getOrElse { LocalDate.now() }
                    DatePickerDialog(
                        context,
                        { _, year, month, day -> onDate(LocalDate.of(year, month + 1, day).toString()) },
                        parsed.year, parsed.monthValue - 1, parsed.dayOfMonth
                    ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
                },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Choose date", color = ExcuseInk) }
            OutlinedTextField(
                value = reason,
                onValueChange = onReason,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                label = { Text("Reason for absence") },
                placeholder = { Text("Explain why your child was absent…") },
                minLines = 3,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                supportingText = { Text(reason.length.toString() + "/1000 characters", color = ExcuseMuted) }
            )
            Button(
                onClick = onSubmit,
                enabled = enabled && selected != null && reason.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ExcuseInk),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (enabled) "Submit for school review" else "Submitting…", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ExcuseLetterCard(
    letter: ExcuseLetterDto,
    canReview: Boolean,
    actionEnabled: Boolean,
    onDecision: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, ExcuseBorder)
    ) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(letter.studentName.ifBlank { "Learner" }, color = ExcuseInk, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                StatusPill(letter.status)
            }
            Text(letter.date + if (letter.backfilled) " • Backfilled" else "", color = ExcuseMuted, fontSize = 11.sp)
            Text(letter.reason, color = ExcuseInk, fontSize = 13.sp, lineHeight = 19.sp)
            if (!letter.submittedByName.isNullOrBlank()) {
                Text("Submitted by " + letter.submittedByName, color = ExcuseMuted, fontSize = 10.sp)
            }
            letter.decisionNote?.takeIf { it.isNotBlank() }?.let {
                Text("School note: " + it, color = ExcuseMuted, fontSize = 11.sp)
            }
            if (canReview && letter.status == "PENDING") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onDecision("REJECTED") }, enabled = actionEnabled, modifier = Modifier.weight(1f)) {
                        Text("Reject", color = Color(0xFF9E473B))
                    }
                    Button(
                        onClick = { onDecision("APPROVED") },
                        enabled = actionEnabled,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = ExcuseInk)
                    ) { Text("Approve") }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: Int, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value.toString(), color = ExcuseInk, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(label, color = ExcuseMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val tint = when (status) {
        "APPROVED" -> Color(0xFF55755B)
        "REJECTED" -> Color(0xFF9E473B)
        else -> ExcuseGold
    }
    Surface(color = tint.copy(alpha = 0.10f), shape = RoundedCornerShape(30.dp)) {
        Text(status.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
            Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = tint, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Notice(message: String, success: Boolean) {
    val tint = if (success) Color(0xFF55755B) else Color(0xFF9E473B)
    Surface(color = tint.copy(alpha = 0.10f), shape = RoundedCornerShape(11.dp)) {
        Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
            if (success) Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = tint)
            Text(message, Modifier.padding(start = 8.dp), color = tint, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}
