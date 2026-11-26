package ph.edu.sfc.connect.ui.attendance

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ph.edu.sfc.connect.data.remote.attendance.AttendanceRosterRowDto
import ph.edu.sfc.connect.domain.model.AcademicLoad

private val RollInk = Color(0xFF3F2A20)
private val RollMuted = Color(0xFF735541)
private val RollPaper = Color(0xFFF8F5EF)
private val RollGold = Color(0xFFB68D4E)
private val RollBorder = Color(0xFFE8DED2)
private val attendanceStatuses = listOf("PRESENT", "LATE", "ABSENT", "EXCUSED")

@Composable
fun FacultyAttendanceScreen(viewModel: FacultyAttendanceViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSaveConfirmation by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.refresh() }

    Surface(Modifier.fillMaxSize(), color = RollPaper) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("FACULTY TOOLS", color = RollMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Text("Class attendance", color = RollInk, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("Daily learner roll call", color = RollMuted, fontSize = 12.sp)
                }
                OutlinedButton(onClick = onBack) { Text("Back", color = RollInk) }
            }
            Spacer(Modifier.height(12.dp))
            LoadPicker(state.loads, state.selectedLoad, state.isSaving, viewModel::selectLoad)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(state.roster?.date ?: "Today • Manila time", color = RollMuted, fontSize = 12.sp)
                TextButton(onClick = viewModel::refresh, enabled = !state.isLoading && !state.isSaving) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = RollInk)
                    Text(" Refresh", color = RollInk)
                }
            }
            state.roster?.let { roster ->
                val summary = roster.summary
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        SummaryValue("Total", summary?.total ?: roster.rows.size)
                        SummaryValue("Present", summary?.present ?: 0)
                        SummaryValue("Late", summary?.late ?: 0)
                        SummaryValue("Absent", summary?.absent ?: 0)
                    }
                }
            }
            state.errorMessage?.let {
                Spacer(Modifier.height(8.dp))
                NoticeCard(it, isSuccess = false)
            }
            state.successMessage?.let {
                Spacer(Modifier.height(8.dp))
                NoticeCard(it, isSuccess = true)
            }
            if (state.isLoading) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RollGold)
                }
            } else {
                val roster = state.roster
                if (roster == null) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("Choose one of your assigned classes to load its attendance roster.", color = RollMuted, fontSize = 13.sp)
                    }
                } else if (roster.rows.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("No enrolled learners were returned for this class.", color = RollMuted, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxWidth().weight(1f).padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(roster.rows, key = { it.enrollmentId }) { row ->
                            AttendanceLearnerRow(
                                row = row,
                                selectedStatus = state.statuses[row.enrollmentId],
                                enabled = !state.isSaving && !roster.isFuture,
                                onSelect = { status -> viewModel.setStatus(row.enrollmentId, status) }
                            )
                        }
                    }
                }
            }
            val roster = state.roster
            Button(
                onClick = { showSaveConfirmation = true },
                enabled = roster != null && !state.isLoading && !state.isSaving && !roster.isFuture &&
                    state.statuses.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RollInk)
            ) {
                Text(if (state.isSaving) "Saving attendance…" else "Save attendance", fontWeight = FontWeight.SemiBold)
            }
            if (roster?.isFuture == true) {
                Text("Future-date attendance is read-only.", color = RollMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }

    if (showSaveConfirmation) {
        AlertDialog(
            onDismissRequest = { showSaveConfirmation = false },
            title = { Text("Save class attendance?", color = RollInk, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This will update attendance records in the school system for " +
                        (state.selectedLoad?.sectionName ?: "this class") + ". Learners you did not mark will remain unchanged.",
                    color = RollMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showSaveConfirmation = false
                    viewModel.saveAttendance()
                }) { Text("Save records", color = RollInk, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveConfirmation = false }) { Text("Cancel", color = RollMuted) }
            }
        )
    }
}

@Composable
private fun LoadPicker(
    loads: List<AcademicLoad>,
    selected: AcademicLoad?,
    disabled: Boolean,
    onSelect: (AcademicLoad) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = loads.isNotEmpty() && !disabled,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                (selected?.subjectCode ?: "Choose class") + "  •  " +
                    (selected?.sectionName ?: "Assigned teaching loads"),
                color = RollInk,
                maxLines = 1
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            loads.forEach { load ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(load.subjectName ?: load.subjectCode.orEmpty(), color = RollInk, fontWeight = FontWeight.SemiBold)
                            Text(load.sectionName ?: "Assigned section", color = RollMuted, fontSize = 11.sp)
                        }
                    },
                    onClick = { expanded = false; onSelect(load) }
                )
            }
        }
    }
}

@Composable
private fun SummaryValue(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value.toString(), color = RollInk, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(label, color = RollMuted, fontSize = 10.sp)
    }
}

@Composable
private fun AttendanceLearnerRow(
    row: AttendanceRosterRowDto,
    selectedStatus: String?,
    enabled: Boolean,
    onSelect: (String) -> Unit
) {
    var expanded by remember(row.enrollmentId) { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(13.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, RollBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(row.displayName, color = RollInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(row.lrn ?: "Student record", color = RollMuted, fontSize = 10.sp)
            }
            Box {
                OutlinedButton(
                    onClick = { expanded = true },
                    enabled = enabled,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text((selectedStatus ?: "Mark") .replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                        color = statusColor(selectedStatus))
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    attendanceStatuses.forEach { value ->
                        DropdownMenuItem(
                            text = { Text(value.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }, color = statusColor(value)) },
                            onClick = { expanded = false; onSelect(value) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeCard(message: String, isSuccess: Boolean) {
    val tint = if (isSuccess) Color(0xFF55755B) else Color(0xFF9E473B)
    Surface(color = tint.copy(alpha = 0.10f), shape = RoundedCornerShape(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (isSuccess) Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = tint)
            Text(message, Modifier.padding(start = 8.dp), color = tint, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}
private fun statusColor(status: String?): Color = when (status) {
    "PRESENT" -> Color(0xFF55755B)
    "LATE" -> Color(0xFF9C7339)
    "ABSENT" -> Color(0xFF9E473B)
    "EXCUSED" -> RollMuted
    else -> RollGold
}
