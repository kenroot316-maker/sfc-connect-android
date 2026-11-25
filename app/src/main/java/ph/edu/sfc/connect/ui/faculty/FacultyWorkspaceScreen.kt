package ph.edu.sfc.connect.ui.faculty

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

private val FacultyBrown = Color(0xFF4A3024)
private val FacultyBrownLight = Color(0xFF6B4938)
private val FacultyIvory = Color(0xFFF7F2E9)
private val FacultyGold = Color(0xFFC6A15B)

@Composable
fun FacultyWorkspaceScreen(viewModel: FacultyWorkspaceViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    Surface(Modifier.fillMaxSize(), color = FacultyIvory) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("TEACHING & LEARNING", color = FacultyBrownLight, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Text("Faculty workspace", color = FacultyBrown, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                    Text("Your assigned classes and weekly schedule", color = FacultyBrownLight, fontSize = 13.sp)
                }
                OutlinedButton(onClick = onBack) { Text("Back", color = FacultyBrown) }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = viewModel::refresh,
                enabled = state.isConfigured && !state.isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = FacultyBrown)
            ) { Text("Refresh my classes") }
            if (state.isCached) {
                val savedAt = state.lastSyncedAtMillis?.let {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
                } ?: "an earlier session"
                Surface(Modifier.fillMaxWidth(), color = Color(0xFFEFE8D9), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("OFFLINE COPY • SAVED ON THIS DEVICE", color = FacultyBrown, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Last synced $savedAt. Teaching records are read-only until you reconnect.", color = FacultyBrownLight, fontSize = 12.sp)
                    }
                }
            }
            if (state.isLoading) {
                Spacer(Modifier.height(12.dp))
                CircularProgressIndicator(color = FacultyGold)
            }
            state.errorMessage?.let { message ->
                Spacer(Modifier.height(10.dp))
                Surface(color = Color(0xFFFFF4E2), shape = RoundedCornerShape(12.dp)) {
                    Text(message, Modifier.padding(13.dp), color = FacultyBrown, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f).padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        if (state.assignedLoads.isEmpty()) "MY ASSIGNED CLASSES" else "MY CLASSES • ${state.assignedLoads.size}",
                        color = FacultyBrownLight, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp
                    )
                }
                if (state.assignedLoads.isEmpty()) {
                    item {
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(14.dp)) {
                            Text(
                                "No assigned classes are available to display yet. This may mean the service is not connected or no teaching loads are assigned.",
                                Modifier.padding(15.dp), color = FacultyBrownLight, fontSize = 13.sp, lineHeight = 19.sp
                            )
                        }
                    }
                }
                items(state.assignedLoads, key = { it.id }) { load ->
                    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(15.dp), shadowElevation = 1.dp) {
                        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(load.subjectName ?: load.subjectCode ?: "Assigned subject", color = FacultyBrown, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                listOfNotNull(load.subjectCode, load.sectionName).joinToString(" • ").ifBlank { "Class details" },
                                color = FacultyBrownLight, fontSize = 12.sp
                            )
                            Text("WEEKLY SCHEDULE", color = FacultyBrown, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            if (load.schedule.isEmpty()) {
                                Text("No schedule has been published for this class.", color = FacultyBrownLight, fontSize = 12.sp)
                            } else {
                                load.schedule.forEach { entry ->
                                    Text(
                                        "${entry.day}  •  ${entry.start}–${entry.end}" + (entry.room?.takeIf { it.isNotBlank() }?.let { "  •  $it" } ?: ""),
                                        color = FacultyBrownLight, fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
