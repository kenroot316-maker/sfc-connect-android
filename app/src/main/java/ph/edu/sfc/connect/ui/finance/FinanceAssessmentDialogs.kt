package ph.edu.sfc.connect.ui.finance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import ph.edu.sfc.connect.domain.model.*

private val AssessmentBrown = Color(0xFF3F2A20)
private val AssessmentMuted = Color(0xFF806E62)
private val AssessmentGold = Color(0xFFB68D4E)
private val AssessmentMoney = NumberFormat.getCurrencyInstance(Locale("en", "PH"))

@Composable
internal fun FinanceAssessmentEntryDialog(
    state: FinanceOperationsUiState,
    viewModel: FinanceOperationsViewModel,
    onDismiss: () -> Unit,
    onCompleted: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var studentQuery by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }
    var yearId by remember { mutableStateOf(state.academicYears.firstOrNull()?.id.orEmpty()) }
    var studentMenu by remember { mutableStateOf(false) }
    var yearMenu by remember { mutableStateOf(false) }
    var review by remember { mutableStateOf(false) }
    val selectedFees = remember { mutableStateListOf<String>() }
    val student = state.students.firstOrNull { it.id == studentId }
    val year = state.academicYears.firstOrNull { it.id == yearId }
    val activeFees = state.fees.filter { it.active }
    val chosenFees = activeFees.filter { it.id in selectedFees }
    val total = chosenFees.sumOf { it.amount }

    AlertDialog(
        onDismissRequest = { if (!state.saving) onDismiss() },
        title = { Text(if (review) "Review student assessment" else "Create student assessment") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (!review) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = studentQuery, onValueChange = { studentQuery = it; studentId = "" },
                            label = { Text("Search learner name or LRN") }, singleLine = true, enabled = !state.saving, modifier = Modifier.weight(1f))
                        TextButton(enabled = !state.saving && !state.loadingStudents, onClick = { viewModel.searchStudents(studentQuery) }) {
                            Text(if (state.loadingStudents) "…" else "Search")
                        }
                    }
                    Box {
                        OutlinedButton(onClick = { studentMenu = true }, enabled = !state.saving && !state.loadingStudents, modifier = Modifier.fillMaxWidth()) {
                            Text(student?.let { it.displayName + (it.lrn?.let { lrn -> " · $lrn" } ?: "") } ?: "Select student")
                        }
                        DropdownMenu(expanded = studentMenu, onDismissRequest = { studentMenu = false }) {
                            state.students.forEach { option ->
                                DropdownMenuItem(text = { Text(option.displayName + (option.lrn?.let { " · $it" } ?: "")) },
                                    onClick = { studentId = option.id; studentMenu = false })
                            }
                            if (state.students.isEmpty()) DropdownMenuItem(text = { Text("No learners in the current result. Search again.") },
                                onClick = { studentMenu = false }, enabled = false)
                        }
                    }
                    Box {
                        OutlinedButton(onClick = { yearMenu = true }, enabled = !state.saving, modifier = Modifier.fillMaxWidth()) {
                            Text(year?.code ?: "Select academic year")
                        }
                        DropdownMenu(expanded = yearMenu, onDismissRequest = { yearMenu = false }) {
                            state.academicYears.take(1).forEach { option ->
                                DropdownMenuItem(text = { Text(option.code + if (option.isActive) " · Active" else "") },
                                    onClick = { yearId = option.id; yearMenu = false })
                            }
                        }
                    }
                    Text("This API currently posts single-student assessments to the latest-starting academic year. Historical-year selection will be enabled after explicit-year support is deployed.", color = AssessmentMuted, fontSize = 10.sp)
                    Text("Active fee items", color = AssessmentBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    if (activeFees.isEmpty()) Text("No active fee items are available.", color = AssessmentMuted, fontSize = 11.sp)
                    activeFees.forEach { fee ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = fee.id in selectedFees, onCheckedChange = { checked ->
                                if (checked && fee.id !in selectedFees) selectedFees.add(fee.id)
                                if (!checked) selectedFees.remove(fee.id)
                            }, enabled = !state.saving)
                            Column(Modifier.weight(1f)) {
                                Text(fee.name, color = AssessmentBrown, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                Text(fee.category + (fee.gradeLevel?.let { " · $it" } ?: ""), color = AssessmentMuted, fontSize = 9.sp)
                            }
                            Text(AssessmentMoney.format(fee.amount), color = AssessmentBrown, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${chosenFees.size} selected fee items", color = AssessmentMuted, fontSize = 10.sp)
                        Text(AssessmentMoney.format(total), color = AssessmentBrown, fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    Text(student?.displayName ?: "Selected learner", color = AssessmentBrown, fontWeight = FontWeight.Bold)
                    Text("Academic year: ${year?.code ?: "—"}", color = AssessmentMuted, fontSize = 11.sp)
                    chosenFees.forEach { fee ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(fee.name, Modifier.weight(1f), color = AssessmentBrown, fontSize = 11.sp)
                            Text(AssessmentMoney.format(fee.amount), color = AssessmentBrown, fontSize = 11.sp)
                        }
                    }
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Assessment total", color = AssessmentBrown, fontWeight = FontWeight.Bold)
                        Text(AssessmentMoney.format(total), color = AssessmentBrown, fontWeight = FontWeight.ExtraBold)
                    }
                    Text("Creating this assessment posts a fee charge to the selected learner's account. Existing assessments are not replaced.", color = AssessmentMuted, fontSize = 10.sp)
                }
                if (state.loadingStudents) LinearProgressIndicator(Modifier.fillMaxWidth(), color = AssessmentGold)
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp) }
            }
        },
        confirmButton = {
            Button(enabled = !state.saving && student != null && year != null && chosenFees.isNotEmpty(), onClick = {
                if (!review) review = true else {
                    val input = FinanceCreateAssessmentInput(student!!.id, chosenFees.map { it.id }, year!!.id, year.code)
                    scope.launch { if (viewModel.createAssessment(input)) onCompleted() }
                }
            }, colors = ButtonDefaults.buttonColors(containerColor = AssessmentBrown)) {
                Text(if (state.saving) "Creating…" else if (review) "Confirm and create" else "Review assessment")
            }
        },
        dismissButton = {
            TextButton(enabled = !state.saving, onClick = { if (review) review = false else onDismiss() }) {
                Text(if (review) "Back" else "Cancel")
            }
        }
    )
}

@Composable
internal fun FinanceBulkAssessmentDialog(
    state: FinanceOperationsUiState,
    viewModel: FinanceOperationsViewModel,
    onDismiss: () -> Unit,
    onCompleted: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var scopeType by remember { mutableStateOf("SECTION") }
    var yearId by remember { mutableStateOf(state.activeAcademicYearId ?: state.academicYears.firstOrNull()?.id.orEmpty()) }
    var sectionId by remember { mutableStateOf("") }
    var gradeLevel by remember { mutableStateOf("") }
    var yearMenu by remember { mutableStateOf(false) }
    var sectionMenu by remember { mutableStateOf(false) }
    var gradeMenu by remember { mutableStateOf(false) }
    var review by remember { mutableStateOf(false) }
    val selectedFees = remember { mutableStateListOf<String>() }
    val activeFees = state.fees.filter { it.active }
    val chosenFees = activeFees.filter { it.id in selectedFees }
    val year = state.academicYears.firstOrNull { it.id == yearId }
    val section = state.sections.firstOrNull { it.id == sectionId }
    val levels = state.sections.mapNotNull { it.gradeLevel?.takeIf(String::isNotBlank) }.distinct().sorted()
    val currentInput = if (year == null || chosenFees.isEmpty()) null else FinanceBulkAssessmentInput(
        scopeType,
        if (scopeType == "SECTION") sectionId.takeIf(String::isNotBlank) else null,
        if (scopeType == "GRADE_LEVEL") gradeLevel.takeIf(String::isNotBlank) else null,
        year.id, year.code, chosenFees.map { it.id }
    )
    val preview = currentInput?.let { if (state.bulkPreviewFor == it) state.bulkPreview else null }
    val previewValid = preview != null && currentInput != null && state.bulkPreviewFor == currentInput
    val canRun = previewValid && preview != null && isFinanceBulkTargetCountAllowed(preview.targets)

    LaunchedEffect(state.activeAcademicYearId) {
        if (yearId.isBlank() && !state.activeAcademicYearId.isNullOrBlank()) yearId = state.activeAcademicYearId
    }
    LaunchedEffect(yearId) {
        if (yearId.isNotBlank()) {
            viewModel.clearBulkAssessmentPreview()
            review = false
            viewModel.loadFinanceSections(yearId)
        }
    }
    fun invalidatePreview() {
        review = false
        viewModel.clearBulkAssessmentPreview()
    }

    AlertDialog(
        onDismissRequest = { if (!state.saving) onDismiss() },
        title = { Text(if (review) "Review bulk assessment run" else "Bulk assessment setup") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 590.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!review) {
                    Text("Choose the enrollment scope. The preview counts only active ENROLLED records for the academic year and reports existing assessments separately.", color = AssessmentMuted, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = scopeType == "SECTION", onClick = { scopeType = "SECTION"; sectionId = ""; gradeLevel = ""; invalidatePreview() }, label = { Text("Section") })
                        FilterChip(selected = scopeType == "GRADE_LEVEL", onClick = { scopeType = "GRADE_LEVEL"; sectionId = ""; gradeLevel = ""; invalidatePreview() }, label = { Text("Grade level") })
                    }
                    Box {
                        OutlinedButton(onClick = { yearMenu = true }, enabled = !state.saving, modifier = Modifier.fillMaxWidth()) {
                            Text(year?.code ?: "Select academic year")
                        }
                        DropdownMenu(expanded = yearMenu, onDismissRequest = { yearMenu = false }) {
                            state.academicYears.forEach { option ->
                                DropdownMenuItem(text = { Text(option.code + if (option.isActive) " · Active" else "") }, onClick = {
                                    yearId = option.id; yearMenu = false; sectionId = ""; gradeLevel = ""; invalidatePreview()
                                })
                            }
                        }
                    }
                    if (scopeType == "SECTION") {
                        Box {
                            OutlinedButton(onClick = { sectionMenu = true }, enabled = !state.loadingSections && !state.saving, modifier = Modifier.fillMaxWidth()) {
                                Text(section?.let { "${it.name} · ${it.gradeLevel ?: it.levelType ?: "Section"}" } ?: if (state.loadingSections) "Loading sections…" else "Select section")
                            }
                            DropdownMenu(expanded = sectionMenu, onDismissRequest = { sectionMenu = false }) {
                                state.sections.forEach { option ->
                                    DropdownMenuItem(text = { Text("${option.name} · ${option.gradeLevel ?: option.levelType ?: "Section"}") }, onClick = {
                                        sectionId = option.id; sectionMenu = false; invalidatePreview()
                                    })
                                }
                                if (state.sections.isEmpty()) DropdownMenuItem(text = { Text("No sections for this year") }, onClick = { sectionMenu = false }, enabled = false)
                            }
                        }
                    } else {
                        Box {
                            OutlinedButton(onClick = { gradeMenu = true }, enabled = !state.loadingSections && !state.saving, modifier = Modifier.fillMaxWidth()) {
                                Text(gradeLevel.ifBlank { if (state.loadingSections) "Loading grade levels…" else "Select grade level" })
                            }
                            DropdownMenu(expanded = gradeMenu, onDismissRequest = { gradeMenu = false }) {
                                levels.forEach { level -> DropdownMenuItem(text = { Text(level) }, onClick = {
                                    gradeLevel = level; gradeMenu = false; invalidatePreview()
                                }) }
                                if (levels.isEmpty()) DropdownMenuItem(text = { Text("No grade levels for this year") }, onClick = { gradeMenu = false }, enabled = false)
                            }
                        }
                    }
                    Text("Fee items to apply", color = AssessmentBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    if (activeFees.isEmpty()) Text("No active fee items are configured.", color = AssessmentMuted, fontSize = 10.sp)
                    activeFees.forEach { fee ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = fee.id in selectedFees, onCheckedChange = { checked ->
                                if (checked && fee.id !in selectedFees) selectedFees.add(fee.id)
                                if (!checked) selectedFees.remove(fee.id)
                                invalidatePreview()
                            }, enabled = !state.saving)
                            Text(fee.name, Modifier.weight(1f), color = AssessmentBrown, fontSize = 10.sp)
                            Text(AssessmentMoney.format(fee.amount), color = AssessmentBrown, fontSize = 10.sp)
                        }
                    }
                    Button(
                        enabled = !state.saving && !state.loadingBulkPreview && currentInput != null &&
                            (scopeType != "SECTION" || sectionId.isNotBlank()) &&
                            (scopeType != "GRADE_LEVEL" || gradeLevel.isNotBlank()),
                        onClick = { val input = currentInput ?: return@Button; scope.launch { viewModel.previewBulkAssessment(input) } },
                        colors = ButtonDefaults.buttonColors(containerColor = AssessmentBrown)
                    ) { Text(if (state.loadingBulkPreview) "Previewing…" else "Preview eligible learners") }
                    if (previewValid && preview != null) {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F1E7)), shape = RoundedCornerShape(12.dp)) {
                            Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${preview.targets} eligible · ${preview.skipped} already assessed", color = AssessmentBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("The server preview uses the selected academic year and enrollment scope. Fee amounts are snapshotted when assessments are created.", color = AssessmentMuted, fontSize = 10.sp)
                                if (preview.targets > FINANCE_BULK_ASSESSMENT_MAX_TARGETS) Text("This exceeds the 500-student safety limit. Narrow the scope and preview again.", color = Color(0xFF9A3B31), fontSize = 10.sp)
                                if (preview.targets == 0) Text("There are no new eligible assessments to create for this scope.", color = AssessmentMuted, fontSize = 10.sp)
                            }
                        }
                    }
                } else {
                    Text("${preview?.targets ?: 0} assessments will be created", color = AssessmentBrown, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Text("Scope: ${if (scopeType == "SECTION") "Section ${section?.name ?: "selected"}" else "Grade level $gradeLevel"}", color = AssessmentMuted, fontSize = 11.sp)
                    Text("Academic year: ${year?.code ?: "—"}", color = AssessmentMuted, fontSize = 11.sp)
                    Text("Fee items: ${chosenFees.size} · per-learner total: ${AssessmentMoney.format(chosenFees.sumOf { it.amount })}", color = AssessmentBrown, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("${preview?.skipped ?: 0} existing assessments will be skipped. The server executes the full run as one transaction; if it fails, no partial set is committed.", color = AssessmentMuted, fontSize = 10.sp)
                    Text("This action posts charges to every eligible learner in the selected scope. Confirm the year, scope and fee items before continuing.", color = Color(0xFF8C3028), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
                if (state.loadingBulkPreview) LinearProgressIndicator(Modifier.fillMaxWidth(), color = AssessmentGold)
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp) }
            }
        },
        confirmButton = {
            if (!review) {
                Button(enabled = canRun && !state.saving, onClick = { review = true }, colors = ButtonDefaults.buttonColors(containerColor = AssessmentBrown)) { Text("Review bulk run") }
            } else {
                Button(enabled = canRun && !state.saving, onClick = {
                    val input = currentInput ?: return@Button
                    scope.launch { if (viewModel.createBulkAssessment(input)) onCompleted() }
                }, colors = ButtonDefaults.buttonColors(containerColor = AssessmentBrown)) {
                    Text(if (state.saving) "Creating…" else "Create ${preview?.targets ?: 0} assessments")
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !state.saving, onClick = { if (review) review = false else onDismiss() }) { Text(if (review) "Back" else "Cancel") }
        }
    )
}
