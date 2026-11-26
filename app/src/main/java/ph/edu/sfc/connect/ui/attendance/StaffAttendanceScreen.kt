package ph.edu.sfc.connect.ui.attendance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import ph.edu.sfc.connect.data.remote.attendance.StaffAttendanceDayRowDto
import ph.edu.sfc.connect.data.remote.attendance.StaffAttendanceMonthRowDto

private val StaffInk = Color(0xFF3F2A20)
private val StaffMuted = Color(0xFF735541)
private val StaffPaper = Color(0xFFF8F5EF)
private val StaffGold = Color(0xFFB68D4E)
private val StaffBorder = Color(0xFFE8DED2)
private val StaffGreen = Color(0xFF55755B)
private val StaffRed = Color(0xFF9E473B)
private val StaffAmber = Color(0xFF9C7339)

@Composable
fun StaffAttendanceScreen(viewModel: StaffAttendanceViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    var pendingScan by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(viewModel) { viewModel.refresh() }

    Surface(Modifier.fillMaxSize(), color = StaffPaper) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("SFC STAFF SERVICES", color = StaffMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                    Text("Staff attendance", color = StaffInk, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("Your own attendance and campus daily overview", color = StaffMuted, fontSize = 12.sp)
                }
                OutlinedButton(onClick = onBack) { Text("Back", color = StaffInk) }
            }
            if (viewModel.canReadCampusOverview()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(state.tab == StaffAttendanceTab.MY_RECORD, { viewModel.selectTab(StaffAttendanceTab.MY_RECORD) }, label = { Text("My attendance") })
                    FilterChip(state.tab == StaffAttendanceTab.CAMPUS_OVERVIEW, { viewModel.selectTab(StaffAttendanceTab.CAMPUS_OVERVIEW) }, label = { Text("Campus overview") })
                }
            }
            state.error?.let { StaffNotice(it, false) }
            state.message?.let { StaffNotice(it, state.lastScanApplied != false) }
            if (state.loading || state.scanning) LinearProgressIndicator(Modifier.fillMaxWidth(), color = StaffGold)
            when (state.tab) {
                StaffAttendanceTab.MY_RECORD -> MyStaffAttendanceContent(
                    month = state.month,
                    report = state.monthRecord,
                    scanKind = viewModel.suggestedScanKind(),
                    canScan = viewModel.canScanSelf(),
                    busy = state.loading || state.scanning,
                    onPreviousMonth = { viewModel.changeMonth(-1) },
                    onNextMonth = { viewModel.changeMonth(1) },
                    onScan = { pendingScan = it }
                )
                StaffAttendanceTab.CAMPUS_OVERVIEW -> CampusStaffAttendanceContent(
                    date = state.date,
                    rows = state.dayOverview?.rows.orEmpty(),
                    staff = state.dayOverview?.summary?.staff ?: 0,
                    recorded = state.dayOverview?.summary?.recorded ?: 0,
                    notRecorded = state.dayOverview?.summary?.notIn ?: 0,
                    loaded = state.dayOverview != null,
                    onPreviousDay = { viewModel.changeDate(-1) },
                    onNextDay = { viewModel.changeDate(1) },
                    nextDisabled = state.date >= currentManilaDateForUi()
                )
            }
        }
    }

    pendingScan?.let { kind ->
        val label = if (kind == "IN") "check in" else "check out"
        AlertDialog(
            onDismissRequest = { pendingScan = null },
            title = { Text("Confirm staff " + label, color = StaffInk, fontWeight = FontWeight.Bold) },
            text = { Text("Record your " + label + " now using your signed-in school account. The server applies your campus work schedule and prevents duplicate scans.", color = StaffMuted) },
            confirmButton = {
                TextButton(onClick = { pendingScan = null; viewModel.scan(kind) }) {
                    Text(if (kind == "IN") "Confirm check-in" else "Confirm check-out", color = StaffInk, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { pendingScan = null }) { Text("Cancel", color = StaffMuted) } }
        )
    }
}

@Composable
private fun ColumnScope.MyStaffAttendanceContent(
    month: String,
    report: ph.edu.sfc.connect.data.remote.attendance.StaffAttendanceMonthDto?,
    scanKind: String?,
    canScan: Boolean,
    busy: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onScan: (String) -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Monthly record", color = StaffInk, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onPreviousMonth, enabled = !busy) { Text("‹", color = StaffInk, fontSize = 20.sp) }
            Text(month, color = StaffInk, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onNextMonth, enabled = !busy && month < currentManilaMonthForUi()) { Text("›", color = StaffInk, fontSize = 20.sp) }
        }
    }
    if (report == null) {
        StaffEmpty("No attendance history is available for this month.")
        return
    }
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, StaffBorder), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(report.name, color = StaffInk, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text("Employee no.: " + (report.employeeNo ?: "Not assigned"), color = StaffMuted, fontSize = 11.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StaffMetric("Present", report.summary?.present ?: 0, StaffGreen)
                StaffMetric("Late", report.summary?.late ?: 0, StaffAmber)
                StaffMetric("Absent", report.summary?.absent ?: 0, StaffRed)
                StaffMetric("Excused", report.summary?.excused ?: 0, StaffMuted)
            }
            Text((report.summary?.recorded ?: report.rows.size).toString() + " recorded day(s) • " + report.days + " calendar day(s) in this month", color = StaffMuted, fontSize = 11.sp)
        }
    }
    if (month == currentManilaMonthForUi()) {
        when {
            canScan && scanKind != null -> Button(
                onClick = { onScan(scanKind) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StaffInk)
            ) { Text(if (scanKind == "IN") "Check in now" else "Check out now", fontWeight = FontWeight.SemiBold) }
            canScan -> StaffNotice("Your check-in and check-out scans are already recorded for today.", true)
            else -> StaffNotice("You can review your own attendance here. Your role is not authorized to use the staff scan station.", false)
        }
        report.rows.firstOrNull { it.date == currentManilaDateForUi() }?.let { StaffTodayRecord(it) }
    }
    Text("Daily records", color = StaffInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    if (report.rows.isEmpty()) {
        StaffEmpty("No staff attendance records were returned for this month.")
    } else {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(report.rows, key = { it.date }) { row -> StaffMonthRow(row) }
        }
    }
}

@Composable
private fun ColumnScope.CampusStaffAttendanceContent(
    date: String,
    rows: List<StaffAttendanceDayRowDto>,
    staff: Int,
    recorded: Int,
    notRecorded: Int,
    loaded: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    nextDisabled: Boolean
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Campus staff • daily", color = StaffInk, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onPreviousDay) { Text("‹", color = StaffInk, fontSize = 20.sp) }
            Text(date, color = StaffInk, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onNextDay, enabled = !nextDisabled) { Text("›", color = StaffInk, fontSize = 20.sp) }
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, StaffBorder), shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            StaffMetric("Staff", staff, StaffInk)
            StaffMetric("Recorded", recorded, StaffGreen)
            StaffMetric("Not recorded", notRecorded, StaffAmber)
        }
    }
    Text("Not recorded is not the same as absent. A person is absent only when the attendance record explicitly says so.", color = StaffMuted, fontSize = 11.sp)
    if (rows.isEmpty()) {
        StaffEmpty(if (loaded) "No active staff accounts were returned for this campus and date." else "Loading campus staff attendance…")
    } else {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(rows, key = { it.userId }) { row ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, StaffBorder), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(row.name, color = StaffInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(row.role.replace('_', ' ') + " • " + (row.employeeNo ?: "No employee no."), color = StaffMuted, fontSize = 10.sp)
                            }
                            StaffStatus(row.status, row.recorded)
                        }
                        Text("In: " + formatStaffTime(row.timeIn) + "   Out: " + formatStaffTime(row.timeOut), color = StaffMuted, fontSize = 11.sp)
                        row.minutesLate?.takeIf { it > 0 }?.let { Text(it.toString() + " minute(s) late", color = StaffAmber, fontSize = 10.sp) }
                        row.note?.takeIf { it.isNotBlank() }?.let { Text(it, color = StaffMuted, fontSize = 10.sp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffTodayRecord(row: StaffAttendanceMonthRowDto) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, StaffBorder), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Today's record", color = StaffInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Status: " + (row.status ?: "Not recorded"), color = StaffMuted, fontSize = 11.sp)
                Text("In " + formatStaffTime(row.timeIn) + " • Out " + formatStaffTime(row.timeOut), color = StaffInk, fontSize = 11.sp)
            }
            row.minutesLate?.takeIf { it > 0 }?.let { Text(it.toString() + " minute(s) late", color = StaffAmber, fontSize = 10.sp) }
        }
    }
}

@Composable
private fun StaffMonthRow(row: StaffAttendanceMonthRowDto) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, StaffBorder), shape = RoundedCornerShape(11.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(row.date, color = StaffInk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Text("In " + formatStaffTime(row.timeIn) + " • Out " + formatStaffTime(row.timeOut), color = StaffMuted, fontSize = 10.sp)
            }
            StaffStatus(row.status, true)
        }
    }
}

@Composable
private fun StaffMetric(label: String, value: Int, tint: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value.toString(), color = tint, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(label, color = StaffMuted, fontSize = 9.sp)
    }
}

@Composable
private fun StaffStatus(status: String?, recorded: Boolean) {
    val pair = when {
        !recorded -> "Not recorded" to StaffMuted
        status == "PRESENT" -> "Present" to StaffGreen
        status == "LATE" -> "Late" to StaffAmber
        status == "ABSENT" -> "Absent" to StaffRed
        status == "EXCUSED" -> "Excused" to StaffMuted
        else -> (status ?: "Recorded") to StaffInk
    }
    Surface(color = pair.second.copy(alpha = .12f), shape = RoundedCornerShape(50)) {
        Text(pair.first, Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = pair.second, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StaffNotice(message: String, success: Boolean) {
    val tint = if (success) StaffGreen else StaffRed
    Surface(color = tint.copy(alpha = .10f), shape = RoundedCornerShape(11.dp)) {
        Text(message, Modifier.fillMaxWidth().padding(11.dp), color = tint, fontSize = 11.sp)
    }
}

@Composable
private fun StaffEmpty(message: String) {
    Box(Modifier.fillMaxWidth().padding(22.dp), contentAlignment = Alignment.Center) {
        Text(message, color = StaffMuted, fontSize = 12.sp)
    }
}

private fun formatStaffTime(value: String?): String {
    if (value.isNullOrBlank()) return "—"
    return runCatching {
        DateTimeFormatter.ofPattern("h:mm a", Locale.US)
            .withZone(ZoneId.of("Asia/Manila"))
            .format(Instant.parse(value))
    }.getOrElse { value.take(16).replace('T', ' ') }
}

private fun currentManilaMonthForUi(): String =
    java.text.SimpleDateFormat("yyyy-MM", Locale.US)
        .apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Manila") }
        .format(java.util.Date())

private fun currentManilaDateForUi(): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
        .apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Manila") }
        .format(java.util.Date())
