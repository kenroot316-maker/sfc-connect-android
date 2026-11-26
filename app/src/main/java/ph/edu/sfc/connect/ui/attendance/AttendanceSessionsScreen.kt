package ph.edu.sfc.connect.ui.attendance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import ph.edu.sfc.connect.data.remote.attendance.AttendanceScanLogEntryDto
import ph.edu.sfc.connect.data.remote.attendance.AttendanceSessionListItemDto
import ph.edu.sfc.connect.data.remote.attendance.AttendanceSessionRowDto
import ph.edu.sfc.connect.domain.model.AcademicLoad
import ph.edu.sfc.connect.domain.model.AcademicSection

private val SessionInk = Color(0xFF3F2A20)
private val SessionMuted = Color(0xFF735541)
private val SessionPaper = Color(0xFFF8F5EF)
private val SessionGold = Color(0xFFB68D4E)
private val SessionBorder = Color(0xFFE8DED2)
private val SessionGreen = Color(0xFF386B4A)
private val SessionRed = Color(0xFF9A3E2E)
private val SessionAmber = Color(0xFF9C7339)

@Composable
fun AttendanceSessionsScreen(viewModel: AttendanceSessionsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    var selectionExpanded by remember { mutableStateOf(false) }
    var closeConfirm by remember { mutableStateOf(false) }
    var showLedger by remember { mutableStateOf(false) }
    LaunchedEffect(viewModel) { viewModel.refresh() }

    Surface(Modifier.fillMaxSize(), color = SessionPaper) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("SFC ACADEMIC SERVICES", color = SessionMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text(if (state.board == null) "Attendance sessions" else "Session board", color = SessionInk, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("Live class attendance and scanner ledger", color = SessionMuted, fontSize = 12.sp)
                }
                OutlinedButton(onClick = { if (state.board != null) { showLedger = false; viewModel.loadSessions() } else onBack() }) {
                    Text(if (state.board != null) "Sessions" else "Back", color = SessionInk)
                }
            }

            state.error?.let { SessionNotice(it, success = false) }
            state.message?.let { SessionNotice(it, success = state.scanApplied != false) }
            if (state.loading || state.opening || state.scanning || state.closing) {
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = SessionGold)
            }

            val board = state.board
            if (board == null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sessions for", color = SessionInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { viewModel.changeDate(-1) }, enabled = !state.loading) { Text("‹", color = SessionInk, fontSize = 20.sp) }
                        Text(state.date, color = SessionInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        TextButton(onClick = { viewModel.changeDate(1) }, enabled = !state.loading && state.date < currentSessionDate()) { Text("›", color = SessionInk, fontSize = 20.sp) }
                    }
                }
                if (viewModel.canWrite()) OpenSessionPanel(
                    loads = state.loads,
                    sections = state.sections,
                    source = state.source,
                    selectedLoadId = state.selectedLoadId,
                    selectedSectionId = state.selectedSectionId,
                    startsAt = state.startsAt,
                    endsAt = state.endsAt,
                    graceMinutes = state.graceMinutes,
                    busy = state.loading || state.opening,
                    onSource = viewModel::selectSource,
                    onLoad = viewModel::selectLoad,
                    onSection = viewModel::selectSection,
                    onStartsAt = viewModel::updateStartsAt,
                    onEndsAt = viewModel::updateEndsAt,
                    onGrace = viewModel::updateGraceMinutes,
                    onOpen = viewModel::openSession
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("OPEN & CLOSED SESSIONS", color = SessionInk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = viewModel::loadSessions, enabled = !state.loading) { Text("Refresh", color = SessionInk) }
                }
                if (state.sessions.isEmpty()) {
                    SessionEmpty(if (state.loading) "Loading sessions…" else "No attendance sessions were found for this date.")
                } else {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(state.sessions, key = { it.id }) { item ->
                            SessionListCard(item) { viewModel.openBoard(item.id) }
                        }
                    }
                }
            } else {
                SessionBoardContent(
                    board = board,
                    scannerValue = state.scannerValue,
                    scanKind = state.scanKind,
                    scanning = state.scanning || state.loading,
                    closing = state.closing,
                    showLedger = showLedger,
                    scanLog = state.scanLog?.scans.orEmpty(),
                    onScannerValue = viewModel::updateScannerValue,
                    onScanKind = viewModel::selectScanKind,
                    onScan = viewModel::scan,
                    onRefresh = viewModel::refreshBoard,
                    onClose = { closeConfirm = true },
                    onToggleLedger = {
                        showLedger = !showLedger
                        if (showLedger && state.scanLog == null) viewModel.loadScanLog()
                    }
                )
            }
        }
    }

    if (closeConfirm && state.board != null) {
        AlertDialog(
            onDismissRequest = { closeConfirm = false },
            title = { Text("Close attendance session?", color = SessionInk, fontWeight = FontWeight.Bold) },
            text = { Text("Closing finalizes this session and prevents further check-in/check-out scans. The recorded attendance and scan ledger remain available for review.", color = SessionMuted) },
            confirmButton = {
                TextButton(onClick = { closeConfirm = false; viewModel.closeSession() }, enabled = !state.closing) {
                    Text("Close session", color = SessionRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { closeConfirm = false }) { Text("Cancel", color = SessionMuted) } }
        )
    }
}

@Composable
private fun OpenSessionPanel(
    loads: List<AcademicLoad>,
    sections: List<AcademicSection>,
    source: AttendanceSessionSource,
    selectedLoadId: String?,
    selectedSectionId: String?,
    startsAt: String,
    endsAt: String,
    graceMinutes: String,
    busy: Boolean,
    onSource: (AttendanceSessionSource) -> Unit,
    onLoad: (String) -> Unit,
    onSection: (String) -> Unit,
    onStartsAt: (String) -> Unit,
    onEndsAt: (String) -> Unit,
    onGrace: (String) -> Unit,
    onOpen: () -> Unit
) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, SessionBorder)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("OPEN A NEW SESSION", color = SessionInk, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = source == AttendanceSessionSource.CLASS_LOAD, onClick = { onSource(AttendanceSessionSource.CLASS_LOAD) }, label = { Text("Class subject") })
                FilterChip(selected = source == AttendanceSessionSource.HOMEROOM_SECTION, onClick = { onSource(AttendanceSessionSource.HOMEROOM_SECTION) }, label = { Text("Homeroom") })
            }
            when (source) {
                AttendanceSessionSource.CLASS_LOAD -> {
                    val selected = loads.firstOrNull { it.id == selectedLoadId }
                    var expanded by remember { mutableStateOf(false) }
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                        Text(selected?.let { "${it.subjectCode ?: "Subject"} • ${it.sectionName ?: "Section"}" } ?: "Choose a class load", color = SessionInk)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        loads.forEach { load ->
                            DropdownMenuItem(
                                text = { Text("${load.subjectCode ?: "Subject"} • ${load.subjectName ?: ""} — ${load.sectionName ?: "Section"}") },
                                onClick = { onLoad(load.id); expanded = false }
                            )
                        }
                    }
                    Text("Class session times and section roster are derived from the selected timetable load.", color = SessionMuted, fontSize = 10.sp)
                }
                AttendanceSessionSource.HOMEROOM_SECTION -> {
                    val selected = sections.firstOrNull { it.id == selectedSectionId }
                    var expanded by remember { mutableStateOf(false) }
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                        Text(selected?.let { "${it.levelType} • ${it.gradeLevel} • ${it.name}" } ?: "Choose a homeroom section", color = SessionInk)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        sections.forEach { section ->
                            DropdownMenuItem(
                                text = { Text("${section.levelType} • ${section.gradeLevel} • ${section.name} • ${section.adviserName ?: "No adviser"}") },
                                onClick = { onSection(section.id); expanded = false }
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        OutlinedTextField(value = startsAt, onValueChange = onStartsAt, modifier = Modifier.weight(1f), label = { Text("Start HH:mm") }, singleLine = true, enabled = !busy)
                        OutlinedTextField(value = endsAt, onValueChange = onEndsAt, modifier = Modifier.weight(1f), label = { Text("End HH:mm") }, singleLine = true, enabled = !busy)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = graceMinutes, onValueChange = onGrace, modifier = Modifier.weight(1f), label = { Text("Grace minutes") }, singleLine = true, enabled = !busy)
                Button(onClick = onOpen, enabled = !busy && (if (source == AttendanceSessionSource.CLASS_LOAD) selectedLoadId != null else selectedSectionId != null), colors = ButtonDefaults.buttonColors(containerColor = SessionInk)) {
                    Text(if (busy) "Opening…" else "Open session")
                }
            }
        }
    }
}

@Composable
private fun SessionListCard(item: AttendanceSessionListItemDto, onOpen: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, SessionBorder)) {
        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.sectionName, color = SessionInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("${item.levelType} • ${item.gradeLevel} • ${item.subjectCode ?: "Homeroom"}", color = SessionMuted, fontSize = 10.sp)
                }
                SessionStatus(item.status)
            }
            Text("${item.marked} recorded • ${item.startsAt?.take(5) ?: "Timetable"}–${item.endsAt?.take(5) ?: "—"} • Grace ${item.graceMinutes} min", color = SessionMuted, fontSize = 10.sp)
            OutlinedButton(onClick = onOpen, modifier = Modifier.fillMaxWidth()) { Text("Open live board", color = SessionInk) }
        }
    }
}

@Composable
private fun SessionBoardContent(
    board: ph.edu.sfc.connect.data.remote.attendance.AttendanceSessionBoardDto,
    scannerValue: String,
    scanKind: String,
    scanning: Boolean,
    closing: Boolean,
    showLedger: Boolean,
    scanLog: List<AttendanceScanLogEntryDto>,
    onScannerValue: (String) -> Unit,
    onScanKind: (String) -> Unit,
    onScan: () -> Unit,
    onRefresh: () -> Unit,
    onClose: () -> Unit,
    onToggleLedger: () -> Unit
) {
    val session = board.session
    val summary = board.summary
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(session.sectionName, color = SessionInk, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("${session.levelType} • ${session.gradeLevel} • ${session.subjectCode ?: "Homeroom"} • ${session.date}", color = SessionMuted, fontSize = 10.sp)
            Text("Opened by ${session.openedByName ?: "School staff"} • Grace ${session.graceMinutes} minutes", color = SessionMuted, fontSize = 10.sp)
        }
        SessionStatus(session.status)
    }
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, SessionBorder)) {
        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            SessionMetric("Learners", summary?.total ?: board.rows.size, SessionInk)
            SessionMetric("Marked", summary?.marked ?: 0, SessionGreen)
            SessionMetric("Unmarked", summary?.unmarked ?: 0, SessionAmber)
            SessionMetric("Late", summary?.late ?: 0, SessionRed)
        }
    }
    if (session.status == "OPEN") {
        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, SessionBorder)) {
            Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("LEARNER ID SCANNER", color = SessionInk, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("Type an LRN or use a USB/Bluetooth keyboard-wedge scanner. Each accepted or rejected scan is saved in the ledger.", color = SessionMuted, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    FilterChip(selected = scanKind == "IN", onClick = { onScanKind("IN") }, label = { Text("Check-in") })
                    FilterChip(selected = scanKind == "OUT", onClick = { onScanKind("OUT") }, label = { Text("Check-out") })
                }
                OutlinedTextField(
                    value = scannerValue,
                    onValueChange = onScannerValue,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Learner LRN") },
                    singleLine = true,
                    enabled = !scanning,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onScan() })
                )
                Button(onClick = onScan, enabled = scannerValue.isNotBlank() && !scanning, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = SessionInk)) {
                    Text(if (scanning) "Submitting scan…" else if (scanKind == "IN") "Record check-in" else "Record check-out")
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onRefresh, enabled = !scanning && !closing, modifier = Modifier.weight(1f)) { Text("Refresh board", color = SessionInk) }
        OutlinedButton(onClick = onToggleLedger, enabled = !scanning, modifier = Modifier.weight(1f)) { Text(if (showLedger) "Hide scan ledger" else "Scan ledger", color = SessionInk) }
        if (session.status == "OPEN") {
            Button(onClick = onClose, enabled = !scanning && !closing, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = SessionRed)) {
                Text(if (closing) "Closing…" else "Close session")
            }
        }
    }
    if (showLedger) {
        Text("RECENT SCAN LEDGER", color = SessionInk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val rows = scanLog.ifEmpty { board.scans.map { scan ->
            AttendanceScanLogEntryDto(
                id = scan.id, kind = scan.kind, result = scan.result, idValue = scan.idValue,
                scannedAt = scan.scannedAt, personName = scan.personName,
                scannedByName = scan.scannedByName, sessionId = session.id,
                sectionName = session.sectionName, deviceLabel = scan.deviceLabel
            )
        } }
        if (rows.isEmpty()) SessionEmpty("No scans have been recorded for this session.")
        else LazyColumn(Modifier.height(210.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            items(rows, key = { it.id }) { row -> ScanLogCard(row) }
        }
    }
    Text("CLASS ROSTER", color = SessionInk, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    if (board.rows.isEmpty()) SessionEmpty("No enrolled learners were returned for this section.")
    else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(board.rows, key = { it.enrollmentId }) { row -> SessionLearnerCard(row) }
    }
}

@Composable
private fun SessionLearnerCard(row: AttendanceSessionRowDto) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, SessionBorder)) {
        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(row.displayName, color = SessionInk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Text("LRN: ${row.lrn ?: "Not recorded"} • In ${formatSessionTime(row.timeIn)} • Out ${formatSessionTime(row.timeOut)}", color = SessionMuted, fontSize = 10.sp)
                row.minutesLate?.takeIf { it > 0 }?.let { Text("${it} minutes late", color = SessionAmber, fontSize = 10.sp) }
                row.note?.takeIf { it.isNotBlank() }?.let { Text(it, color = SessionMuted, fontSize = 10.sp) }
            }
            SessionStatus(if (row.scanned) row.status ?: "RECORDED" else "NOT_RECORDED")
        }
    }
}

@Composable
private fun ScanLogCard(row: AttendanceScanLogEntryDto) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(9.dp), border = BorderStroke(1.dp, SessionBorder)) {
        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(row.personName ?: row.idValue, color = SessionInk, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                SessionStatus(row.result)
            }
            Text("${row.kind} • ${row.idValue} • ${formatSessionTime(row.scannedAt)}", color = SessionMuted, fontSize = 10.sp)
            Text("Scanned by ${row.scannedByName ?: "—"} • ${row.deviceLabel ?: "Unknown device"}", color = SessionMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun SessionMetric(label: String, value: Int, tint: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value.toString(), color = tint, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(label, color = SessionMuted, fontSize = 9.sp)
    }
}

@Composable
private fun SessionStatus(status: String) {
    val label = status.replace('_', ' ')
    val color = when (status) {
        "OPEN", "ACCEPTED", "PRESENT" -> SessionGreen
        "LATE", "NOT_RECORDED" -> SessionAmber
        "CLOSED", "ABSENT", "REJECTED", "ERROR" -> SessionRed
        else -> SessionMuted
    }
    Surface(color = color.copy(alpha = .12f), shape = RoundedCornerShape(50)) {
        Text(label, Modifier.padding(horizontal = 8.dp, vertical = 4.dp), color = color, fontWeight = FontWeight.SemiBold, fontSize = 9.sp)
    }
}

@Composable
private fun SessionNotice(message: String, success: Boolean) {
    val color = if (success) SessionGreen else SessionRed
    Surface(color = color.copy(alpha = .10f), shape = RoundedCornerShape(10.dp)) {
        Text(message, Modifier.fillMaxWidth().padding(10.dp), color = color, fontSize = 11.sp)
    }
}

@Composable
private fun SessionEmpty(message: String) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(10.dp)) {
        Text(message, Modifier.padding(12.dp), color = SessionMuted, fontSize = 11.sp)
    }
}

private fun formatSessionTime(value: String?): String {
    if (value.isNullOrBlank()) return "—"
    return runCatching {
        DateTimeFormatter.ofPattern("h:mm a", Locale.US).withZone(ZoneId.of("Asia/Manila")).format(Instant.parse(value))
    }.getOrElse { value.take(16).replace('T', ' ') }
}

private fun currentSessionDate(): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
        .apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Manila") }
        .format(java.util.Date())
