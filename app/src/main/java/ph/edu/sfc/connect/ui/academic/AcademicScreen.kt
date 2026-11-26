package ph.edu.sfc.connect.ui.academic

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

private val Brown = Color(0xFF3F2A20)
private val BrownLight = Color(0xFF735541)
private val Ivory = Color(0xFFF8F5EF)
private val Gold = Color(0xFFB68D4E)

@Composable
fun AcademicScreen(viewModel: AcademicViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    Surface(Modifier.fillMaxSize(), color = Ivory) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("LEARNING SERVICES", color = BrownLight, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Text("Academics", color = Brown, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("School structure and teaching information", color = BrownLight, fontSize = 13.sp)
                }
                OutlinedButton(onClick = onBack) { Text("Back", color = Brown) }
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = viewModel::refresh,
                enabled = state.isConfigured && !state.isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = Brown)
            ) { Text("Refresh") }
            if (state.isCached) {
                val savedAt = state.lastSyncedAtMillis?.let {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
                } ?: "an earlier session"
                Surface(Modifier.fillMaxWidth(), color = Color(0xFFEFE8D9), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("OFFLINE COPY • SAVED ON THIS DEVICE", color = Brown, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Last synced $savedAt. Academic catalogue is read-only until reconnected.", color = BrownLight, fontSize = 12.sp)
                    }
                }
            }
            if (state.isLoading) {
                Spacer(Modifier.height(12.dp))
                CircularProgressIndicator(color = Gold)
            }
            state.errorMessage?.let {
                Spacer(Modifier.height(10.dp))
                Surface(color = Color(0xFFFFF4E2), shape = RoundedCornerShape(12.dp)) {
                    Text(it, Modifier.padding(13.dp), color = Brown, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { SectionHeading("ACADEMIC YEARS") }
                if (state.years.isEmpty()) item { EmptyAcademicCard("Academic year information will appear here when connected.") }
                items(state.years, key = { "year-" + it.id }) { year ->
                    AcademicCard(year.code, year.startsAt + " – " + year.endsAt, if (year.isActive) "ACTIVE" else "ARCHIVED")
                }
                item { SectionHeading("SECTIONS") }
                if (state.sections.isEmpty()) item { EmptyAcademicCard("Authorized section information will appear here.") }
                items(state.sections, key = { "section-" + it.id }) { section ->
                    AcademicCard(section.name, section.levelType + " • " + section.gradeLevel, section.academicYearCode ?: section.program.orEmpty())
                }
                item { SectionHeading("SUBJECTS") }
                if (state.subjects.isEmpty()) item { EmptyAcademicCard("Subject catalogue will appear here.") }
                items(state.subjects, key = { "subject-" + it.id }) { subject ->
                    AcademicCard(subject.name, subject.code + " • " + subject.levelType + " • " + subject.gradeLevel, subject.units?.let { it.toString() + " units" } ?: "SUBJECT")
                }
                item { SectionHeading("FACULTY DIRECTORY") }
                if (state.faculty.isEmpty()) item { EmptyAcademicCard("Faculty directory will appear here.") }
                items(state.faculty, key = { "faculty-" + it.id }) { member ->
                    AcademicCard(member.name, member.email, "FACULTY")
                }
                item { SectionHeading("CLASS LOADS") }
                if (state.loads.isEmpty()) item { EmptyAcademicCard("Class schedules and loads will appear here.") }
                items(state.loads, key = { "load-" + it.id }) { load ->
                    AcademicCard(load.subjectName ?: load.subjectCode ?: "Class load", (load.sectionName ?: "Section pending") + " • " + (load.facultyName ?: "Faculty pending"), load.schedule.joinToString { it.day + " " + it.start + "–" + it.end }.ifBlank { "SCHEDULE" })
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(value: String) {
    Text(value, color = BrownLight, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
}

@Composable
private fun AcademicCard(title: String, subtitle: String, meta: String) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(14.dp), shadowElevation = 1.dp) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = Brown, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = BrownLight, fontSize = 12.sp)
            Text(meta, color = Brown, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EmptyAcademicCard(message: String) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(13.dp)) {
        Text(message, Modifier.padding(14.dp), color = BrownLight, fontSize = 12.sp, lineHeight = 18.sp)
    }
}
