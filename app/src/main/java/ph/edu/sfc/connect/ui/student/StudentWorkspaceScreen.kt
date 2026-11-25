package ph.edu.sfc.connect.ui.student

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.DateFormat
import java.util.Date
import ph.edu.sfc.connect.domain.model.StudentGradeTerm

private val StudentBrown = Color(0xFF4A3024)
private val StudentMuted = Color(0xFF6B4938)
private val StudentIvory = Color(0xFFF7F2E9)
private val StudentGold = Color(0xFFC6A15B)

@Composable
fun StudentWorkspaceScreen(viewModel: StudentWorkspaceViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    Surface(Modifier.fillMaxSize(), color = StudentIvory) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("MY SCHOOL LIFE", color = StudentMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Text("Learning hub", color = StudentBrown, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("Classes, grades and attendance", color = StudentMuted, fontSize = 13.sp)
                }
                OutlinedButton(onClick = onBack) { Text("Back", color = StudentBrown) }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = viewModel::refresh, enabled = state.isConfigured && !state.isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = StudentBrown)) { Text("Refresh my records") }
            if (state.isCached) {
                val savedAt = state.lastSyncedAtMillis?.let {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
                } ?: "an earlier session"
                Surface(
                    Modifier.fillMaxWidth(),
                    color = Color(0xFFEFE8D9),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("OFFLINE COPY • SAVED ON THIS DEVICE", color = StudentBrown, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Last synced $savedAt. Reconnect to refresh your records.", color = StudentMuted, fontSize = 12.sp)
                    }
                }
            }
            if (state.isLoading) CircularProgressIndicator(color = StudentGold)
            state.errorMessage?.let {
                Surface(Modifier.fillMaxWidth().padding(top = 10.dp), color = Color(0xFFFFF4E2), shape = RoundedCornerShape(12.dp)) {
                    Text(it, Modifier.padding(13.dp), color = StudentBrown, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }
            LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.profile?.let { profile ->
                    item {
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(15.dp)) {
                            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("${profile.firstName} ${profile.lastName}", color = StudentBrown, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Text(listOfNotNull(profile.gradeLevel, profile.sectionName, profile.academicYearCode).joinToString(" • ").ifBlank { "No current enrollment details" }, color = StudentMuted, fontSize = 13.sp)
                                profile.campusName?.let { Text(it, color = StudentMuted, fontSize = 12.sp) }
                            }
                        }
                    }
                }
                state.attendance?.let { attendance ->
                    item {
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(15.dp)) {
                            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("ATTENDANCE • ${attendance.month}", color = StudentBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(attendance.rate?.let { "${it}% attendance rate" } ?: "No attendance rate available", color = StudentBrown, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Text("Present ${attendance.present}  •  Late ${attendance.late}  •  Absent ${attendance.absent}  •  Excused ${attendance.excused}", color = StudentMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }
                state.schedule?.let { schedule ->
                    item {
                        Text("MY CLASSES ${schedule.termCode?.let { "• $it" } ?: ""}", color = StudentBrown, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    if (schedule.rows.isEmpty()) item {
                        Text("No class schedule has been published for your current enrollment.", color = StudentMuted, fontSize = 13.sp)
                    }
                    items(schedule.rows) { row ->
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(row.subject, color = StudentBrown, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                Text("${row.code} • ${row.facultyName ?: "Faculty not listed"}", color = StudentMuted, fontSize = 12.sp)
                                row.entries.forEach { entry ->
                                    Text("${entry.day} • ${entry.start}–${entry.end}${entry.room?.let { " • $it" } ?: ""}", color = StudentMuted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                state.grades?.let { grades ->
                    item { Text("MY GRADES", color = StudentBrown, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    if (grades.terms.isEmpty()) item {
                        Text("No published grade records are available yet.", color = StudentMuted, fontSize = 13.sp)
                    }
                    items(grades.terms) { term -> GradeTermCard(term) }
                }
                state.attendance?.recent?.takeIf { it.isNotEmpty() }?.let { records ->
                    item { Text("RECENT ATTENDANCE", color = StudentBrown, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    items(records) { record ->
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(12.dp)) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(record.subject ?: "Class attendance", color = StudentBrown, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(record.date, color = StudentMuted, fontSize = 11.sp)
                                }
                                Text(record.status, color = StudentBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GradeTermCard(term: StudentGradeTerm) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${term.code} • ${term.academicYearCode}", color = StudentBrown, fontWeight = FontWeight.Bold)
                Text(term.gwa?.toString() ?: "—", color = StudentBrown, fontWeight = FontWeight.Bold)
            }
            term.subjects.forEach { subject ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(subject.name, color = StudentBrown, fontSize = 13.sp)
                        Text(subject.code, color = StudentMuted, fontSize = 11.sp)
                    }
                    Text(subject.final?.toString() ?: "Pending", color = StudentBrown, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}
