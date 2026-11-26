package ph.edu.sfc.connect.ui.enrollment

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ph.edu.sfc.connect.domain.model.*

private val RegistrarBrown = Color(0xFF3F2A20)
private val RegistrarIvory = Color(0xFFF8F5EF)
private val RegistrarGold = Color(0xFFB68D4E)

@Composable
fun RegistrarScreen(viewModel: RegistrarViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingCsv by remember { mutableStateOf<String?>(null) }
    val csvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val content = pendingCsv
        if (uri != null && content != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: error("Unable to open the selected document.")
                        output.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                    }.isSuccess
                }
                pendingCsv = null
                viewModel.finishSf1CsvExport(saved)
            }
        } else {
            pendingCsv = null
            viewModel.finishSf1CsvExport(false)
        }
    }
    LaunchedEffect(state.sf1CsvContent) {
        val content = state.sf1CsvContent
        if (content != null) {
            pendingCsv = content
            val report = state.sf1
            val baseName = report?.let { "SF1-${it.sectionName}-${it.academicYear}" } ?: "SFC-SF1-Register"
            val safeName = baseName.replace(Regex("[^A-Za-z0-9._-]+"), "-").trim('-').ifBlank { "SFC-SF1-Register" }
            csvExportLauncher.launch("$safeName.csv")
        }
    }
    var candidateToEnroll by remember { mutableStateOf<EnrollmentCandidate?>(null) }
    var enrollmentToUpdate by remember { mutableStateOf<EnrollmentRecord?>(null) }
    var enrollmentToMove by remember { mutableStateOf<EnrollmentRecord?>(null) }
    var pendingStatus by remember { mutableStateOf("DROPPED") }
    var selectedCandidateIds by remember { mutableStateOf(setOf<String>()) }
    var confirmBatchEnrollment by remember { mutableStateOf(false) }
    LaunchedEffect(viewModel) { viewModel.refresh(); viewModel.loadSections() }
    Surface(Modifier.fillMaxSize(), color = RegistrarIvory) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("SIS • REGISTRAR", color = RegistrarBrown, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        when { state.sf1 != null -> "DepEd SF1 register"; state.selectedLearner != null -> "Learner profile"; else -> "Learner records" },
                        color = RegistrarBrown, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold
                    )
                    Text("Campus-scoped learner and enrollment records", color = RegistrarBrown.copy(alpha = .72f), style = MaterialTheme.typography.bodySmall)
                    Text("Academic year: ${state.activeAcademicYearCode ?: "Loading…"}", color = RegistrarBrown, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(onClick = { when { state.sf1 != null -> viewModel.closeSf1(); state.selectedLearner != null -> viewModel.closeLearner(); else -> onBack() } }) {
                    Text(if (state.sf1 != null || state.selectedLearner != null) "List" else "Back", color = RegistrarBrown)
                }
            }
            when {
                state.sf1 != null -> Sf1Content(state.sf1!!, onExport = viewModel::exportSf1Csv, exporting = state.loading)
                state.selectedLearner != null -> LearnerProfileContent(state.selectedLearner!!, viewModel)
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("directory" to "Directory", "enrollments" to "Enrollments", "candidates" to "Candidates").forEach { (key, label) ->
                            FilterChip(selected = state.activeTab == key, onClick = { selectedCandidateIds = emptySet(); viewModel.selectTab(key) }, label = { Text(label) })
                        }
                    }
                    OutlinedTextField(value = state.query, onValueChange = { value -> selectedCandidateIds = emptySet(); viewModel.updateQuery(value) }, modifier = Modifier.fillMaxWidth(), label = { Text("Search name or LRN") }, singleLine = true)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        var expanded by remember { mutableStateOf(false) }
                        Box(Modifier.weight(1f)) {
                            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(state.levelType.ifBlank { "All levels" }, color = RegistrarBrown) }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                listOf("" to "All levels", "JHS" to "JHS", "SHS" to "SHS", "COLLEGE" to "COLLEGE").forEach { (value, label) ->
                                    DropdownMenuItem(text = { Text(label) }, onClick = { selectedCandidateIds = emptySet(); viewModel.updateLevel(value); expanded = false })
                                }
                            }
                        }
                        Button(onClick = viewModel::refresh, colors = ButtonDefaults.buttonColors(containerColor = RegistrarBrown)) { Text("Search") }
                    }
                    if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = RegistrarGold)
                    when (state.activeTab) {
                        "enrollments" -> LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.enrollments, key = { it.id }) { item -> EnrollmentCard(item, viewModel.canWriteRecords(), { enrollmentToUpdate = item; pendingStatus = item.status }, { enrollmentToMove = item; viewModel.updateSectionId(item.sectionId) }) }
                            if (state.enrollments.isEmpty() && !state.loading) item { EmptyRegistrar("No enrollment records returned for these filters.") }
                        }
                        "candidates" -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionPicker(state.sections, state.sectionIdInput, viewModel::updateSectionId)
                            if (viewModel.canWriteRecords()) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${selectedCandidateIds.size} selected", color = RegistrarBrown, style = MaterialTheme.typography.bodySmall)
                                    Button(
                                        onClick = { confirmBatchEnrollment = true },
                                        enabled = selectedCandidateIds.isNotEmpty() && state.sectionIdInput.isNotBlank() && !state.writeBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = RegistrarBrown)
                                    ) { Text("Enroll selected") }
                                }
                            }
                            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.candidates, key = { it.id }) { candidate ->
                                    Column {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (viewModel.canWriteRecords()) {
                                                Checkbox(
                                                    checked = candidate.id in selectedCandidateIds,
                                                    onCheckedChange = { checked ->
                                                        selectedCandidateIds = if (checked) selectedCandidateIds + candidate.id else selectedCandidateIds - candidate.id
                                                    }
                                                )
                                            }
                                            Column(Modifier.weight(1f)) {
                                                RegistrarCard(candidate.name, "LRN: ${candidate.lrn ?: "Not recorded"} • ${candidate.sex ?: "Sex not recorded"}", "No enrollment for the selected academic year")
                                                if (viewModel.canWriteRecords()) OutlinedButton(onClick = { candidateToEnroll = candidate }, enabled = state.sectionIdInput.isNotBlank() && !state.writeBusy, modifier = Modifier.fillMaxWidth()) { Text("Enroll individually") }
                                            }
                                        }
                                    }
                                }
                                if (state.candidates.isEmpty() && !state.loading) item { EmptyRegistrar("No unenrolled learner candidates found.") }
                            }
                        }
                        else -> LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.directory, key = { it.id }) { learner ->
                                RegistrarCard(learner.displayName, "LRN: ${learner.lrn ?: "Not recorded"} • ${learner.levelType ?: "No level"} / ${learner.gradeLevel ?: "No grade"}", "${learner.sectionName ?: "No current section"} • ${learner.academicYearCode ?: "No academic year"} • ${learner.status}") { viewModel.openLearner(learner.id) }
                            }
                            if (state.directory.isEmpty() && !state.loading) item { EmptyRegistrar("No learners found for these filters.") }
                        }
                    }
                }
            }
            state.writeMessage?.let { Text(it, color = Color(0xFF236B45), style = MaterialTheme.typography.bodySmall) }
            if (state.writeBusy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = RegistrarGold)
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
    }
    if (confirmBatchEnrollment) {
        val section = state.sections.firstOrNull { it.id == state.sectionIdInput }
        AlertDialog(
            onDismissRequest = { confirmBatchEnrollment = false },
            title = { Text("Confirm batch enrollment") },
            text = { Text("Enroll ${selectedCandidateIds.size} selected learners into ${section?.name ?: "the selected section"}? The server will skip duplicates and learners who exceed section capacity. No capacity override will be applied.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.batchEnrollCandidates(selectedCandidateIds.toList(), state.sectionIdInput)
                        selectedCandidateIds = emptySet()
                        confirmBatchEnrollment = false
                    },
                    enabled = !state.writeBusy
                ) { Text("Enroll selected") }
            },
            dismissButton = { TextButton(onClick = { confirmBatchEnrollment = false }) { Text("Cancel") } }
        )
    }

    candidateToEnroll?.let { candidate ->
        val section = state.sections.firstOrNull { it.id == state.sectionIdInput }
        AlertDialog(
            onDismissRequest = { candidateToEnroll = null },
            title = { Text("Confirm learner enrollment") },
            text = { Text("Enroll ${candidate.name} into ${section?.name ?: "the selected section"} for the selected academic year? The server will validate campus scope, duplicates and section capacity.") },
            confirmButton = { TextButton(onClick = { viewModel.enrollCandidate(candidate.id, state.sectionIdInput); candidateToEnroll = null }, enabled = !state.writeBusy) { Text("Confirm enrollment") } },
            dismissButton = { TextButton(onClick = { candidateToEnroll = null }) { Text("Cancel") } }
        )
    }
    enrollmentToMove?.let { enrollment ->
        AlertDialog(
            onDismissRequest = { enrollmentToMove = null },
            title = { Text("Reassign learner section") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Learner: ${enrollment.learnerName}")
                    Text("Current section: ${enrollment.sectionName}")
                    SectionPicker(state.sections.filter { it.id != enrollment.sectionId }, state.sectionIdInput.takeIf { it != enrollment.sectionId } ?: "", viewModel::updateSectionId)
                    Text("The server only permits a move within the same academic year and checks destination capacity.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.reassignEnrollment(enrollment.id, state.sectionIdInput); enrollmentToMove = null },
                    enabled = !state.writeBusy && state.sectionIdInput.isNotBlank() && state.sectionIdInput != enrollment.sectionId
                ) { Text("Confirm move") }
            },
            dismissButton = { TextButton(onClick = { enrollmentToMove = null }) { Text("Cancel") } }
        )
    }

    enrollmentToUpdate?.let { enrollment ->
        AlertDialog(
            onDismissRequest = { enrollmentToUpdate = null },
            title = { Text("Change enrollment status") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Learner: ${enrollment.learnerName}")
                    Text("Current status: ${enrollment.status}")
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { expanded = true }) { Text(pendingStatus) }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            listOf("TRANSFERRED_OUT", "DROPPED", "GRADUATED").forEach { status ->
                                DropdownMenuItem(text = { Text(status) }, onClick = { pendingStatus = status; expanded = false })
                            }
                        }
                    }
                    Text("This action is recorded in the school audit log.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { viewModel.changeEnrollmentStatus(enrollment.id, pendingStatus); enrollmentToUpdate = null }, enabled = !state.writeBusy && pendingStatus != enrollment.status) { Text("Confirm change") } },
            dismissButton = { TextButton(onClick = { enrollmentToUpdate = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SectionPicker(sections: List<ph.edu.sfc.connect.domain.model.AcademicSection>, selectedId: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            val selected = sections.firstOrNull { it.id == selectedId }
            Text(selected?.let { "${it.levelType} • ${it.gradeLevel} • ${it.name}" } ?: "Choose enrollment section", color = RegistrarBrown)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            sections.forEach { section ->
                DropdownMenuItem(text = { Text("${section.levelType} • ${section.gradeLevel} • ${section.name}") }, onClick = { onSelect(section.id); expanded = false })
            }
        }
    }
}

@Composable
private fun RegistrarCard(title: String, subtitle: String, detail: String, onClick: (() -> Unit)? = null) {
    Card(onClick = onClick ?: {}, modifier = Modifier.fillMaxWidth(), enabled = onClick != null, colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = RegistrarBrown, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = RegistrarBrown.copy(alpha = .8f), style = MaterialTheme.typography.bodySmall)
            Text(detail, color = RegistrarBrown.copy(alpha = .7f), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun EnrollmentCard(item: EnrollmentRecord, canWrite: Boolean, onChangeStatus: () -> Unit, onReassign: () -> Unit) {
    Column {
        RegistrarCard(item.learnerName, "LRN: ${item.lrn ?: "Not recorded"} • ${item.status}", "${item.levelType} / ${item.gradeLevel} • ${item.sectionName} • ${item.academicYear}")
        if (canWrite) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onChangeStatus, modifier = Modifier.weight(1f)) { Text("Change status") }
            OutlinedButton(onClick = onReassign, modifier = Modifier.weight(1f)) { Text("Move section") }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.LearnerProfileContent(profile: LearnerProfile, viewModel: RegistrarViewModel) {
    LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item { ProfileCard("IDENTITY", listOf("Name: ${profile.displayName}", "LRN: ${profile.lrn ?: "Not recorded"}", "Status: ${profile.status}", "Sex: ${profile.sex ?: "Not recorded"}", "Birth date: ${profile.birthDate ?: "Not recorded"}", "Campus: ${profile.campusName ?: "Current campus"}", "Email: ${profile.email ?: "Not recorded"}", "Phone: ${profile.phone ?: "Not recorded"}", "Address: ${profile.address ?: "Not recorded"}")) }
        item { ProfileCard("CURRENT ENROLLMENT", listOf(profile.current ?: "No current enrollment")) }
        item { ProfileCard("GUARDIANS", profile.guardians.map { "${it.name} • ${it.relationship ?: "Relationship not recorded"} • ${it.phone ?: "No phone"}" }.ifEmpty { listOf("No guardian links recorded") }) }
        item { Text("ENROLLMENT HISTORY", color = RegistrarBrown, fontWeight = FontWeight.Bold) }
        items(profile.history) { row -> ProfileCard(row.year, listOf("${row.level} • ${row.section}", "Status: ${row.status}", "Adviser: ${row.adviser ?: "Not assigned"}")) }
        item { ProfileCard("ATTENDANCE SNAPSHOT", listOf(profile.attendance ?: "No attendance payload available")) }
        item { ProfileCard("GRADE SNAPSHOT", listOf(profile.grades ?: "No grades payload available")) }
        item { ProfileCard("FINANCE SNAPSHOT", listOf(profile.finance ?: "No finance payload available")) }
        item {
            Text("DepEd SF1 is generated from the selected campus section. The register includes personal and guardian information; use only for authorized school reporting.", color = RegistrarBrown.copy(alpha = .75f), style = MaterialTheme.typography.bodySmall)
            var sectionMenu by remember { mutableStateOf(false) }
            Box(Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { sectionMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    val selected = viewModel.state.value.sections.firstOrNull { it.id == viewModel.state.value.sectionIdInput }
                    Text(selected?.let { "${it.levelType} • ${it.gradeLevel} • ${it.name}" } ?: "Choose a section", color = RegistrarBrown)
                }
                DropdownMenu(expanded = sectionMenu, onDismissRequest = { sectionMenu = false }) {
                    viewModel.state.value.sections.forEach { section ->
                        DropdownMenuItem(
                            text = { Text("${section.levelType} • ${section.gradeLevel} • ${section.name}") },
                            onClick = { viewModel.updateSectionId(section.id); sectionMenu = false }
                        )
                    }
                }
            }
            Button(onClick = viewModel::loadSf1, enabled = viewModel.state.value.sectionIdInput.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = RegistrarBrown)) { Text("Load SF1 register") }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.Sf1Content(report: Sf1Report, onExport: () -> Unit, exporting: Boolean) {
    LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Button(onClick = onExport, enabled = !exporting, colors = ButtonDefaults.buttonColors(containerColor = RegistrarBrown), modifier = Modifier.fillMaxWidth()) {
                Text(if (exporting) "Preparing CSV…" else "Export SF1 as CSV")
            }
        }
        item { ProfileCard("SCHOOL REGISTER", listOf(report.schoolName, "${report.levelType} • ${report.gradeLevel} • ${report.sectionName}", "Academic year: ${report.academicYear}", "Adviser: ${report.adviserName ?: "Not assigned"}", "Capacity: ${report.capacity}", "Summary: ${report.male} male • ${report.female} female • ${report.total} total")) }
        items(report.rows, key = { it.number }) { row ->
            RegistrarCard("${row.number}. ${row.name}", "LRN: ${row.lrn ?: "Not recorded"} • ${row.sex ?: "Not recorded"} • Age: ${row.age ?: "—"}", "Birth: ${row.birthDate ?: "—"} • Guardian: ${row.guardian ?: "—"} • Contact: ${row.guardianContact ?: "—"}")
        }
    }
}

@Composable
private fun ProfileCard(title: String, lines: List<String>) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = RegistrarBrown, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            lines.forEach { Text(it, color = RegistrarBrown.copy(alpha = .88f), style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun EmptyRegistrar(message: String) {
    Text(message, Modifier.fillMaxWidth().padding(16.dp), color = RegistrarBrown.copy(alpha = .75f))
}
