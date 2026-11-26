package ph.edu.sfc.connect.ui.grading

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ph.edu.sfc.connect.data.remote.grading.GradeRowDto
import ph.edu.sfc.connect.domain.model.AcademicLoad

private val GradeInk = Color(0xFF3F2A20)
private val GradeMuted = Color(0xFF735541)
private val GradePaper = Color(0xFFF8F5EF)
private val GradeGold = Color(0xFFB68D4E)
private val GradeBorder = Color(0xFFE8DED2)

@Composable
fun FacultyGradebookScreen(viewModel: FacultyGradebookViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentSheet = state.sheet
    var showSaveDialog by remember { mutableStateOf(false) }
    var showFinalizeDialog by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.refresh() }

    Surface(Modifier.fillMaxSize(), color = GradePaper) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ACADEMIC RECORDS", color = GradeMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Text("Gradebook", color = GradeInk, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("School grading rules apply by academic level", color = GradeMuted, fontSize = 12.sp)
                }
                OutlinedButton(onClick = onBack) { Text("Back", color = GradeInk) }
            }
            Spacer(Modifier.height(10.dp))
            GradeLoadPicker(state.loads, state.selectedLoad, state.isSaving || state.isFinalizing, viewModel::selectLoad)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = viewModel::refresh, enabled = !state.isLoading && !state.isSaving && !state.isFinalizing) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = GradeInk)
                    Text(" Refresh", color = GradeInk)
                }
            }
            state.errorMessage?.let { Notice(it, false) }
            state.successMessage?.let { Notice(it, true) }

            if (state.isLoading) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GradeGold)
                }
            } else {
                if (currentSheet == null) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("Select a class to open its grade sheet.", color = GradeMuted, fontSize = 13.sp)
                    }
                } else {
                    Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        val scope = currentSheet.scope
                        Text(
                            (scope?.subjectCode ?: "Subject") + " • " + (scope?.sectionName ?: "Class") + " • " + (scope?.termCode ?: "Term"),
                            color = GradeInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                        )
                        if (scope?.isBasicEd == true) {
                            val weights = currentSheet.weights
                            Text(
                                "JHS / SHS • WW " + (weights?.WW ?: 0) + "%  •  PT " + (weights?.PT ?: 0) + "%  •  QA " + (weights?.QA ?: 0) + "%",
                                color = GradeMuted, fontSize = 11.sp
                            )
                        } else {
                            Text("COLLEGE • FINAL grade component", color = GradeMuted, fontSize = 11.sp)
                        }
                        val summary = currentSheet.summary
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            SummaryTile("Students", summary?.total ?: currentSheet.rows.size, Modifier.weight(1f))
                            SummaryTile("Complete", summary?.complete ?: 0, Modifier.weight(1f))
                            SummaryTile("Passing", summary?.passing ?: 0, Modifier.weight(1f))
                            SummaryTile("Average", summary?.average?.toString() ?: "—", Modifier.weight(1f))
                        }
                        if (currentSheet.locked) {
                            Notice("LOCKED" + (currentSheet.lockedByName?.let { " by " + it } ?: "") + " • Score editing is disabled.", false)
                        } else if (currentSheet.reviewState != null) {
                            Text("Record status: " + currentSheet.reviewState, color = GradeMuted, fontSize = 11.sp)
                        }
                    }
                    if (currentSheet.rows.isEmpty()) {
                        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            Text("No enrolled learners were returned for this class.", color = GradeMuted, fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(
                            Modifier.fillMaxWidth().weight(1f).padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(currentSheet.rows, key = { it.enrollmentId }) { row ->
                                GradeLearnerCard(
                                    row = row,
                                    components = if (currentSheet.scope?.isBasicEd == true) listOf("WW", "PT", "QA") else listOf("FINAL"),
                                    canEdit = viewModel.canWrite && !currentSheet.locked,
                                    scoreInputs = state.scoreInputs,
                                    onScoreChange = viewModel::updateScore
                                )
                            }
                        }
                    }
                }
            }

            if (currentSheet != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showSaveDialog = true },
                        enabled = viewModel.canWrite && !currentSheet.locked && !state.isLoading && !state.isSaving && !state.isFinalizing,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(13.dp)
                    ) { Text(if (state.isSaving) "Saving…" else "Save scores", color = GradeInk) }
                    Button(
                        onClick = { showFinalizeDialog = true },
                        enabled = viewModel.canWrite && !currentSheet.locked && !state.isLoading && !state.isSaving && !state.isFinalizing,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GradeInk)
                    ) { Text(if (state.isFinalizing) "Finalizing…" else "Finalize grades") }
                }
                if (!viewModel.canWrite) {
                    Text("Read-only review access", color = GradeMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save official scores?", color = GradeInk, fontWeight = FontWeight.Bold) },
            text = { Text("Changed score cells will be written to the school gradebook for this class and term. The server will validate the scoring rules and record the action in the audit trail.", color = GradeMuted) },
            confirmButton = {
                TextButton(onClick = { showSaveDialog = false; viewModel.saveScores() }) {
                    Text("Save scores", color = GradeInk, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel", color = GradeMuted) } }
        )
    }
    if (showFinalizeDialog) {
        AlertDialog(
            onDismissRequest = { showFinalizeDialog = false },
            title = { Text("Finalize class grades?", color = GradeInk, fontWeight = FontWeight.Bold) },
            text = { Text("The I-LEARN server will apply the official school grading rules to this class. For Basic Education it computes the weighted WW/PT/QA grade and DepEd transmutation; for College it computes the equivalent and remark. Incomplete learners may be skipped. This action is audited.", color = GradeMuted) },
            confirmButton = {
                TextButton(onClick = { showFinalizeDialog = false; viewModel.finalizeGrades() }) {
                    Text("Finalize grades", color = GradeInk, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showFinalizeDialog = false }) { Text("Cancel", color = GradeMuted) } }
        )
    }
}

@Composable
private fun GradeLoadPicker(
    loads: List<AcademicLoad>,
    selected: AcademicLoad?,
    disabled: Boolean,
    onSelect: (AcademicLoad) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = loads.isNotEmpty() && !disabled,
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Text((selected?.subjectCode ?: "Choose class") + " • " + (selected?.sectionName ?: "Teaching loads"),
                color = GradeInk, maxLines = 1)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            loads.forEach { load ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(load.subjectName ?: load.subjectCode.orEmpty(), color = GradeInk, fontWeight = FontWeight.SemiBold)
                            Text(load.sectionName ?: "Assigned section", color = GradeMuted, fontSize = 11.sp)
                        }
                    },
                    onClick = { expanded = false; onSelect(load) }
                )
            }
        }
    }
}

@Composable
private fun SummaryTile(label: String, value: Any, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value.toString(), color = GradeInk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(label, color = GradeMuted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun GradeLearnerCard(
    row: GradeRowDto,
    components: List<String>,
    canEdit: Boolean,
    scoreInputs: Map<String, String>,
    onScoreChange: (String, String, String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GradeBorder)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(row.name ?: listOfNotNull(row.lastName, row.firstName).joinToString(", "),
                        color = GradeInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(row.lrn ?: "Student record", color = GradeMuted, fontSize = 10.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(row.transmuted?.toString() ?: "—", color = GradeInk, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(row.remarks ?: row.descriptor ?: "Pending", color = GradeMuted, fontSize = 9.sp)
                }
            }
            components.forEach { component ->
                val raw = scoreInputs[row.enrollmentId + ":" + component].orEmpty()
                val base = if (component == "FINAL") row.finalGrade?.base else row.components[component]?.base
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(component, color = GradeMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp))
                    OutlinedTextField(
                        value = raw,
                        onValueChange = { onScoreChange(row.enrollmentId, component, it.filter { ch -> ch.isDigit() || ch == '.' }) },
                        enabled = canEdit,
                        modifier = Modifier.weight(1f),
                        label = { Text("Raw score") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Text("/ " + (base?.toString() ?: "100"), color = GradeMuted, fontSize = 11.sp)
                    val percent = if (component == "FINAL") row.finalGrade?.percent else row.components[component]?.percent
                    Text(percent?.toString() ?: "—", color = GradeInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (row.incomplete.isNotEmpty()) {
                Text("Missing: " + row.incomplete.joinToString(", "), color = Color(0xFF9E473B), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun Notice(message: String, success: Boolean) {
    val tint = if (success) Color(0xFF55755B) else Color(0xFF9E473B)
    Surface(color = tint.copy(alpha = 0.10f), shape = RoundedCornerShape(11.dp)) {
        Text(message, Modifier.fillMaxWidth().padding(11.dp), color = tint, fontSize = 11.sp, lineHeight = 16.sp)
    }
}
