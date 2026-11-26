package ph.edu.sfc.connect.ui.admissions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ph.edu.sfc.connect.domain.model.AdmissionAdminDocument
import ph.edu.sfc.connect.domain.model.AdmissionApplicationDetail
import ph.edu.sfc.connect.domain.model.AdmissionApplicationSummary
import ph.edu.sfc.connect.domain.model.AdmissionWindowAdmin

private val Brown = Color(0xFF3F2A20)
private val BrownLight = Color(0xFF735541)
private val Ivory = Color(0xFFF8F5EF)
private val Gold = Color(0xFFB68D4E)

@Composable
fun AdmissionAdminScreen(viewModel: AdmissionAdminViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val detail = state.selectedApplication
    var requirementsWindowId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(viewModel) { viewModel.refresh() }
    Surface(Modifier.fillMaxSize(), color = Ivory) {
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("REGISTRAR WORKSPACE", color = BrownLight, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Text(if (detail == null) "Admissions desk" else detail.applicationNo, color = Brown, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text(if (detail == null) "${state.total} applications in this result set" else detail.status.replace('_', ' '), color = BrownLight, fontSize = 12.sp)
                }
                OutlinedButton(onClick = { if (detail != null) viewModel.closeDetail() else onBack() }) {
                    Text(if (detail != null) "Queue" else "Back", color = Brown)
                }
            }
            if (detail != null) {
                AdmissionDetailContent(detail, state.isDetailLoading, viewModel.canWriteActions(), state.isMutationBusy, viewModel)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = viewModel::refresh, enabled = state.isConfigured && !state.isLoading) {
                        Text("Refresh", color = Brown)
                    }
                    OutlinedButton(onClick = { viewModel.updateStatusFilter(""); viewModel.refresh() }, enabled = state.isConfigured && !state.isLoading) {
                        Text("All statuses", color = Brown)
                    }
                    Spacer(Modifier.weight(1f))
                    CampusAdmissionCodeControls(
                        canWrite = viewModel.canWriteActions(),
                        busy = state.isMutationBusy,
                        rotatedCode = state.rotatedCampusCode,
                        viewModel = viewModel
                    )
                }
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::updateQuery,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search applicant or reference") },
                    singleLine = true,
                    enabled = state.isConfigured && !state.isLoading
                )
                Button(
                    onClick = viewModel::search,
                    enabled = state.isConfigured && !state.isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Brown)
                ) { Text("Search applications") }
                if (state.windows.isNotEmpty()) {
                    Text("INTAKE WINDOWS", color = Brown, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.windows, key = { it.id }) { window ->
                            AdmissionWindowCard(window, viewModel.canWriteActions()) {
                                requirementsWindowId = window.id
                                viewModel.loadRequirements(window.id)
                            }
                        }
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text("APPLICATION QUEUE • ${state.total}", color = Brown, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        items(state.applications, key = { it.id }) { item ->
                            AdmissionApplicationCard(item) { viewModel.openApplication(item.id) }
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { Text("INTAKE WINDOWS", color = Brown, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                        item { EmptyCard(if (state.isConfigured) "No intake windows were returned." else "The admissions desk will load intake windows and the application queue after secure staging is configured.") }
                        item { Text("APPLICATION QUEUE • ${state.total}", color = Brown, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                        items(state.applications, key = { it.id }) { item -> AdmissionApplicationCard(item) { viewModel.openApplication(item.id) } }
                    }
                }
            }
            state.mutationMessage?.let { NoticeCard(it, success = true) }
            state.errorMessage?.let { NoticeCard(it, success = false) }
            if (state.isLoading || state.isDetailLoading || state.isMutationBusy) CircularProgressIndicator(color = Gold)
        }
    }

    AdmissionRequirementsDialog(
        windowId = requirementsWindowId,
        requirements = state.requirements,
        canWrite = viewModel.canWriteActions(),
        busy = state.isMutationBusy,
        loading = state.isDetailLoading,
        viewModel = viewModel,
        onDismiss = { requirementsWindowId = null }
    )
}

@Composable
private fun AdmissionWindowCard(window: AdmissionWindowAdmin, canWrite: Boolean, onManageRequirements: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(13.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(window.name, color = Brown, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text("${window.status} • ${window.academicYearCode ?: "School year not set"}", color = BrownLight, fontSize = 11.sp)
            Text("${window.opensAt} — ${window.closesAt}", color = BrownLight, fontSize = 10.sp)
            Text("Levels: ${window.levelTypes.joinToString()} • Submissions: ${window.submissions}/${window.submissionCap?.toString() ?: "Uncapped"}", color = BrownLight, fontSize = 11.sp)
            window.campusCode?.let { Text("Applicant code: $it", color = Brown, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            if (canWrite) OutlinedButton(onClick = onManageRequirements, modifier = Modifier.fillMaxWidth()) { Text("Manage document checklist", color = Brown) }
        }
    }
}

@Composable
private fun AdmissionApplicationCard(item: AdmissionApplicationSummary, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(13.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${item.lastName}, ${item.firstName}", color = Brown, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text("${item.applicationNo} • ${item.status.replace('_', ' ')}", color = BrownLight, fontSize = 11.sp)
            Text("${item.levelType} • ${item.gradeLevel} • ${item.applicantType.replace('_', ' ')}", color = BrownLight, fontSize = 11.sp)
            Text("Documents: ${item.docsReceived}/${item.docsTotal}", color = BrownLight, fontSize = 11.sp)
            OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text("Open review record", color = Brown) }
        }
    }
}

@Composable
private fun ColumnScope.AdmissionDetailContent(detail: AdmissionApplicationDetail, loading: Boolean, canWrite: Boolean, busy: Boolean, viewModel: AdmissionAdminViewModel) {
    LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (canWrite) item { AdmissionsDecisionPanel(detail, canWrite, busy, viewModel) }
        item {
            InfoCard("APPLICANT", listOfNotNull(
                "Name: ${listOfNotNull(detail.firstName, detail.middleName, detail.lastName).joinToString(" ")}",
                "Type: ${detail.applicantType}",
                "Level: ${detail.levelType} • ${detail.gradeLevel}",
                detail.program?.let { "Program: $it" },
                detail.track?.let { "Track: $it" },
                detail.schoolYear?.let { "School year: $it" },
                detail.lrn?.let { "LRN: $it" },
                detail.birthDate?.let { "Birth date: $it" },
                detail.birthPlace?.let { "Birth place: $it" },
                detail.sex?.let { "Sex: $it" },
                detail.nationality?.let { "Nationality: $it" },
                detail.religion?.let { "Religion: $it" }
            ))
        }
        item {
            InfoCard("CONTACT & ADDRESS", listOfNotNull(
                detail.guardianName?.let { "Guardian: $it" },
                detail.guardianRelation?.let { "Relationship: $it" },
                detail.guardianPhone?.let { "Phone: $it" },
                detail.guardianEmail?.let { "Email: $it" },
                detail.addressStreet, detail.addressBarangay, detail.addressCity, detail.addressProvince
            ))
        }
        item {
            InfoCard("PREVIOUS SCHOOL", listOfNotNull(
                detail.previousSchool,
                detail.previousSchoolAddress,
                detail.lastGradeCompleted?.let { "Last grade completed: $it" }
            ))
        }
        item {
            InfoCard("REVIEW", listOfNotNull(
                "Status: ${detail.status}",
                detail.submittedAt?.let { "Submitted: $it" },
                detail.reviewedAt?.let { "Reviewed: $it" },
                detail.reviewedByName?.let { "Reviewed by: $it" },
                detail.decisionReason?.let { "Reason: $it" },
                detail.decisionNote?.let { "Note: $it" },
                detail.provisionedStudentId?.let { "Student record created: $it" }
            ))
        }
        item { Text("DOCUMENT CHECKLIST", color = Brown, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
        items(detail.documents, key = { it.id }) { AdmissionDocumentReviewCard(it, canWrite, busy, viewModel) }
        item { Text("APPLICATION ACTIVITY", color = Brown, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
        items(detail.events, key = { it.id }) { event ->
            InfoCard(event.label.ifBlank { event.kind }, listOfNotNull(event.at, event.note, event.actorName))
        }
    }
}

@Composable
private fun InfoCard(title: String, lines: List<String>) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(13.dp)) {
        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = Brown, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            if (lines.isEmpty()) Text("Not provided", color = BrownLight, fontSize = 11.sp)
            lines.forEach { Text(it, color = BrownLight, fontSize = 11.sp, lineHeight = 16.sp) }
        }
    }
}

@Composable
private fun AdmissionAdminDocumentCard(document: AdmissionAdminDocument) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(document.label + if (document.required) " • Required" else " • Optional", color = Brown, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text("${document.status.replace('_', ' ')} • ${document.mode}", color = BrownLight, fontSize = 11.sp)
            document.filename?.let { Text("File: $it (${document.byteSize ?: 0} bytes)", color = BrownLight, fontSize = 10.sp) }
            document.deferredUntil?.let { Text("Due: $it", color = BrownLight, fontSize = 10.sp) }
            if (document.isOverdue) Text("OVERDUE", color = Color(0xFF9A3E2E), fontWeight = FontWeight.Bold, fontSize = 10.sp)
            document.reviewerNote?.let { Text("Note: $it", color = BrownLight, fontSize = 11.sp) }
        }
    }
}

@Composable
private fun EmptyCard(message: String) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp)) {
        Text(message, Modifier.padding(14.dp), color = BrownLight, fontSize = 12.sp, lineHeight = 18.sp)
    }
}
