package ph.edu.sfc.connect.ui.admissions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ph.edu.sfc.connect.domain.model.AdmissionAdminDocument
import ph.edu.sfc.connect.domain.model.AdmissionApplicationDetail
import ph.edu.sfc.connect.domain.model.AdmissionRequirementAdmin
import ph.edu.sfc.connect.domain.model.AdmissionRequirementChanges
import ph.edu.sfc.connect.domain.model.AdmissionRequirementDraft

private val LifecycleBrown = Color(0xFF3F2A20)
private val LifecycleMuted = Color(0xFF735541)
private val LifecycleIvory = Color(0xFFF8F5EF)
private val LifecycleGold = Color(0xFFB68D4E)
private val LifecycleRed = Color(0xFF9A3E2E)
private val LifecycleGreen = Color(0xFF386B4A)

@Composable
fun AdmissionsDecisionPanel(
    detail: AdmissionApplicationDetail,
    canWrite: Boolean,
    busy: Boolean,
    viewModel: AdmissionAdminViewModel
) {
    val decisionable = detail.status in setOf("SUBMITTED", "UNDER_REVIEW", "NEEDS_DOCUMENTS", "EXAM_SCHEDULED")
    var action by remember(detail.id) { mutableStateOf<String?>(null) }
    var reason by remember(detail.id) { mutableStateOf("") }
    var note by remember(detail.id) { mutableStateOf("") }
    var dueAt by remember(detail.id) { mutableStateOf("") }
    var reopenOpen by remember(detail.id) { mutableStateOf(false) }
    var reopenReason by remember(detail.id) { mutableStateOf("") }

    if (canWrite && decisionable) {
        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(13.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("APPLICATION DECISION", color = LifecycleBrown, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { action = "ACCEPT"; reason = ""; note = ""; dueAt = "" }, enabled = !busy, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = LifecycleGreen)) { Text("Accept") }
                    OutlinedButton(onClick = { action = "WAITLIST"; reason = ""; note = ""; dueAt = "" }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Waitlist", color = LifecycleBrown) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { action = "REJECT"; reason = ""; note = ""; dueAt = "" }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Reject", color = LifecycleRed) }
                    OutlinedButton(onClick = { action = "REQUEST_DOCS"; reason = ""; note = ""; dueAt = "" }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Request docs", color = LifecycleBrown) }
                }
            }
        }
    }

    if (canWrite && detail.status in setOf("WAITLISTED", "REJECTED") && detail.provisionedStudentId == null) {
        OutlinedButton(onClick = { reopenOpen = true; reopenReason = "" }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text("Reopen application", color = LifecycleBrown)
        }
    }

    action?.let { selected ->
        val title = when (selected) {
            "ACCEPT" -> "Accept application"
            "WAITLIST" -> "Place on waitlist"
            "REJECT" -> "Reject application"
            else -> "Request documents"
        }
        AlertDialog(
            onDismissRequest = { if (!busy) action = null },
            title = { Text(title, color = LifecycleBrown, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    when (selected) {
                        "ACCEPT" -> Text("Accepting provisions a learner record in the school system. A draft enrollment is created only if the server finds a matching section with capacity. This is a real record-creation action.", color = LifecycleMuted)
                        "REJECT" -> Text("The reason below is shown to the family verbatim. Provide a clear explanation before rejecting.", color = LifecycleMuted)
                        "REQUEST_DOCS" -> Text("The server will request all outstanding required uploaded documents. An optional due date is sent to the family.", color = LifecycleMuted)
                        else -> Text("The application will be placed on the waitlist. A reason is optional.", color = LifecycleMuted)
                    }
                    if (selected == "REJECT" || selected == "WAITLIST") {
                        OutlinedTextField(value = reason, onValueChange = { reason = it.take(2000) }, modifier = Modifier.fillMaxWidth(), label = { Text(if (selected == "REJECT") "Family-visible reason (required)" else "Reason (optional)") }, minLines = 2)
                    }
                    if (selected == "WAITLIST" || selected == "REQUEST_DOCS") {
                        OutlinedTextField(value = note, onValueChange = { note = it.take(2000) }, modifier = Modifier.fillMaxWidth(), label = { Text(if (selected == "REQUEST_DOCS") "Note for family (optional)" else "Internal note (optional)") }, minLines = 2)
                    }
                    if (selected == "REQUEST_DOCS") {
                        OutlinedTextField(value = dueAt, onValueChange = { dueAt = it.take(10) }, modifier = Modifier.fillMaxWidth(), label = { Text("Due date YYYY-MM-DD (optional)") }, singleLine = true)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.decideApplication(selected, reason.takeIf(String::isNotBlank), note.takeIf(String::isNotBlank), dueAt.takeIf(String::isNotBlank))
                        action = null
                    },
                    enabled = !busy && (selected != "REJECT" || reason.isNotBlank()) &&
                        (selected != "REQUEST_DOCS" || dueAt.isBlank() || dueAt.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
                ) { Text("Confirm", color = LifecycleBrown, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { action = null }, enabled = !busy) { Text("Cancel", color = LifecycleMuted) } }
        )
    }

    if (reopenOpen) {
        AlertDialog(
            onDismissRequest = { if (!busy) reopenOpen = false },
            title = { Text("Reopen application", color = LifecycleBrown, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("This clears the previous decision and returns the application to review. The server refuses reopening if a learner record has already been provisioned.", color = LifecycleMuted)
                    OutlinedTextField(value = reopenReason, onValueChange = { reopenReason = it.take(500) }, modifier = Modifier.fillMaxWidth(), label = { Text("Reason (required)") }, minLines = 2)
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.reopenApplication(reopenReason); reopenOpen = false }, enabled = !busy && reopenReason.isNotBlank()) {
                    Text("Confirm reopen", color = LifecycleBrown, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { reopenOpen = false }) { Text("Cancel", color = LifecycleMuted) } }
        )
    }
}

@Composable
fun AdmissionDocumentReviewCard(
    document: AdmissionAdminDocument,
    canWrite: Boolean,
    busy: Boolean,
    viewModel: AdmissionAdminViewModel
) {
    var pendingStatus by remember(document.id, document.status) { mutableStateOf<String?>(null) }
    var reason by remember(document.id, document.status) { mutableStateOf("") }
    val transitions = when (document.status) {
        "UPLOADED" -> listOf("REJECTED", "WAIVED", "EXPECTED")
        "EXPECTED", "REQUESTED", "DEFERRED" -> listOf("UPLOADED")
        "REJECTED", "WAIVED" -> listOf("UPLOADED", "EXPECTED")
        else -> emptyList()
    }
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(document.label + if (document.required) " • Required" else " • Optional", color = LifecycleBrown, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text(document.status.replace('_', ' ') + " • " + document.mode, color = LifecycleMuted, fontSize = 11.sp)
            document.filename?.let { Text("File: $it (" + (document.byteSize ?: 0) + " bytes)", color = LifecycleMuted, fontSize = 10.sp) }
            document.deferredUntil?.let { Text("Due: $it", color = LifecycleMuted, fontSize = 10.sp) }
            if (document.isOverdue) Text("OVERDUE", color = LifecycleRed, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            document.reviewerNote?.let { Text("Note: $it", color = LifecycleMuted, fontSize = 11.sp) }
            if (canWrite && !busy && document.mode == "UPLOAD" && transitions.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    transitions.forEach { status ->
                        OutlinedButton(onClick = { pendingStatus = status; reason = "" }, modifier = Modifier.weight(1f)) {
                            Text(status.replace('_', ' '), color = if (status == "REJECTED") LifecycleRed else LifecycleBrown, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
    pendingStatus?.let { next ->
        AlertDialog(
            onDismissRequest = { if (!busy) pendingStatus = null },
            title = { Text("Update document status", color = LifecycleBrown, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(document.label + " • " + document.code, color = LifecycleMuted)
                    Text("New status: " + next.replace('_', ' '), color = LifecycleBrown, fontWeight = FontWeight.SemiBold)
                    if (next == "REJECTED") {
                        Text("This note is shown to the family verbatim.", color = LifecycleRed, fontSize = 11.sp)
                        OutlinedTextField(value = reason, onValueChange = { reason = it.take(1000) }, modifier = Modifier.fillMaxWidth(), label = { Text("Reason (required)") }, minLines = 2)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.updateDocumentStatus(document.id, next, reason.takeIf(String::isNotBlank)); pendingStatus = null }, enabled = !busy && (next != "REJECTED" || reason.isNotBlank())) {
                    Text("Save status", color = LifecycleBrown, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { pendingStatus = null }) { Text("Cancel", color = LifecycleMuted) } }
        )
    }
}

@Composable
fun CampusAdmissionCodeControls(
    canWrite: Boolean,
    busy: Boolean,
    rotatedCode: String?,
    viewModel: AdmissionAdminViewModel
) {
    var confirm by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    if (canWrite && rotatedCode == null) {
        OutlinedButton(onClick = { confirm = true }, enabled = !busy) { Text("Rotate applicant code", color = LifecycleBrown) }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { if (!busy) confirm = false },
            title = { Text("Rotate campus applicant code?", color = LifecycleBrown, fontWeight = FontWeight.Bold) },
            text = { Text("The current code stops starting new applications immediately after rotation. Families who already hold tracking credentials can continue their applications. Distribute the replacement code only to the intended audience.", color = LifecycleMuted) },
            confirmButton = { TextButton(onClick = { viewModel.rotateCampusCode(); confirm = false }, enabled = !busy) { Text("Rotate code", color = LifecycleRed, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel", color = LifecycleMuted) } }
        )
    }
    rotatedCode?.let { code ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRotatedCode,
            title = { Text("New campus admission code", color = LifecycleBrown, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("The previous code is retired. Copy and distribute this replacement securely.", color = LifecycleMuted)
                    Surface(color = LifecycleIvory, shape = RoundedCornerShape(10.dp)) {
                        Text(code, Modifier.fillMaxWidth().padding(14.dp), color = LifecycleBrown, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { clipboard.setText(AnnotatedString(code)); viewModel.dismissRotatedCode() }) { Text("Copy code", color = LifecycleBrown, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = viewModel::dismissRotatedCode) { Text("Close", color = LifecycleMuted) } }
        )
    }
}

@Composable
fun AdmissionRequirementsDialog(
    windowId: String?,
    requirements: List<AdmissionRequirementAdmin>,
    canWrite: Boolean,
    busy: Boolean,
    loading: Boolean,
    viewModel: AdmissionAdminViewModel,
    onDismiss: () -> Unit
) {
    if (windowId == null) return
    var createOpen by remember(windowId) { mutableStateOf(false) }
    var editTarget by remember(windowId) { mutableStateOf<AdmissionRequirementAdmin?>(null) }
    var deleteTarget by remember(windowId) { mutableStateOf<AdmissionRequirementAdmin?>(null) }
    var code by remember(windowId) { mutableStateOf("") }
    var label by remember(windowId) { mutableStateOf("") }
    var mode by remember(windowId) { mutableStateOf("UPLOAD") }
    var modeMenu by remember(windowId) { mutableStateOf(false) }
    var required by remember(windowId) { mutableStateOf(true) }
    var editLabel by remember(windowId) { mutableStateOf("") }
    var editRequired by remember(windowId) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Window document checklist", color = LifecycleBrown, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Checklist changes affect the public intake form. Retire an item by making it optional when existing applications already reference it.", color = LifecycleMuted, fontSize = 11.sp)
                if (canWrite) Button(onClick = { createOpen = true; code = ""; label = ""; mode = "UPLOAD"; required = true }, enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = LifecycleBrown)) { Text("Add checklist item") }
                LazyColumn(Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(requirements, key = { it.id }) { item ->
                        Surface(Modifier.fillMaxWidth(), color = LifecycleIvory, shape = RoundedCornerShape(9.dp)) {
                            Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(item.label + " • " + item.code, color = LifecycleBrown, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                Text(item.mode + " • " + if (item.required) "Required" else "Optional", color = LifecycleMuted, fontSize = 10.sp)
                                if (canWrite) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(onClick = { editTarget = item; editLabel = item.label; editRequired = item.required }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Edit", color = LifecycleBrown) }
                                    OutlinedButton(onClick = { viewModel.updateRequirement(item.id, AdmissionRequirementChanges(required = !item.required)) }, enabled = !busy, modifier = Modifier.weight(1f)) { Text(if (item.required) "Retire" else "Require", color = LifecycleBrown) }
                                    OutlinedButton(onClick = { deleteTarget = item }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Delete", color = LifecycleRed) }
                                }
                            }
                        }
                    }
                    if (requirements.isEmpty() && !loading) item { Text("No checklist requirements are configured for this window.", color = LifecycleMuted, fontSize = 12.sp) }
                    if (loading) item { Text("Loading checklist…", color = LifecycleMuted, fontSize = 12.sp) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = LifecycleBrown) } }
    )

    if (createOpen) {
        AlertDialog(
            onDismissRequest = { if (!busy) createOpen = false },
            title = { Text("Add checklist item", color = LifecycleBrown, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it.take(60) }, modifier = Modifier.fillMaxWidth(), label = { Text("Code (unique in window)") }, singleLine = true)
                    OutlinedTextField(value = label, onValueChange = { label = it.take(160) }, modifier = Modifier.fillMaxWidth(), label = { Text("Label") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Mode: $mode", color = LifecycleBrown, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { modeMenu = true }) { Text("Change") }
                        DropdownMenu(expanded = modeMenu, onDismissRequest = { modeMenu = false }) {
                            listOf("UPLOAD", "DECLARE", "SCHOOL_REQUESTS").forEach { option ->
                                DropdownMenuItem(text = { Text(option) }, onClick = { mode = option; modeMenu = false })
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = required, onCheckedChange = { required = it })
                        Text("Required / blocks submission", color = LifecycleMuted, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createRequirement(AdmissionRequirementDraft(code.trim(), label.trim(), null, mode, required, emptyList(), emptyList(), null, requirements.size))
                        createOpen = false
                    },
                    enabled = !busy && code.isNotBlank() && label.isNotBlank()
                ) { Text("Create", color = LifecycleBrown, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { createOpen = false }) { Text("Cancel", color = LifecycleMuted) } }
        )
    }

    editTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { if (!busy) editTarget = null },
            title = { Text("Edit checklist item", color = LifecycleBrown, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(item.code + " • " + item.mode, color = LifecycleMuted)
                    OutlinedTextField(value = editLabel, onValueChange = { editLabel = it.take(160) }, modifier = Modifier.fillMaxWidth(), label = { Text("Label") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = editRequired, onCheckedChange = { editRequired = it })
                        Text("Required / blocks submission", color = LifecycleMuted, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.updateRequirement(item.id, AdmissionRequirementChanges(label = editLabel.trim(), required = editRequired)); editTarget = null }, enabled = !busy && editLabel.isNotBlank()) {
                    Text("Save changes", color = LifecycleBrown, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { editTarget = null }) { Text("Cancel", color = LifecycleMuted) } }
        )
    }

    deleteTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { if (!busy) deleteTarget = null },
            title = { Text("Delete checklist item?", color = LifecycleBrown, fontWeight = FontWeight.Bold) },
            text = { Text("Delete " + item.label + "? If application documents already reference this requirement, the server refuses deletion. Retire it by making it optional to preserve application history.", color = LifecycleMuted) },
            confirmButton = { TextButton(onClick = { viewModel.deleteRequirement(item.id); deleteTarget = null }, enabled = !busy) { Text("Delete item", color = LifecycleRed, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = LifecycleMuted) } }
        )
    }
}

@Composable
fun NoticeCard(message: String, success: Boolean) {
    val tint = if (success) LifecycleGreen else LifecycleRed
    Surface(Modifier.fillMaxWidth(), color = tint.copy(alpha = 0.09f), shape = RoundedCornerShape(10.dp)) {
        Text(message, Modifier.padding(12.dp), color = tint, fontSize = 12.sp)
    }
}
