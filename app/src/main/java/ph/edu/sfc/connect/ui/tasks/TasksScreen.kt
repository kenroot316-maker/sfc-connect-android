package ph.edu.sfc.connect.ui.tasks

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ph.edu.sfc.connect.data.remote.tasks.FacultyTaskDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskDto

private val TaskInk = Color(0xFF3F2A20)
private val TaskMuted = Color(0xFF735541)
private val TaskPaper = Color(0xFFF8F5EF)
private val TaskGold = Color(0xFFB68D4E)

@Composable
fun TasksScreen(viewModel: TasksViewModel, role: String) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }

    Surface(Modifier.fillMaxSize(), color = TaskPaper) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("LEARNING", color = TaskMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                    Text(
                        if (role == "STUDENT") "Assignments & quizzes" else "Task centre",
                        color = TaskInk, fontSize = 25.sp, fontWeight = FontWeight.Bold
                    )
                }
                Icon(Icons.Outlined.Assignment, contentDescription = "Tasks", tint = TaskGold)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(onClick = viewModel::refresh, enabled = !state.isLoading) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = TaskInk)
                    Text("  Refresh", color = TaskInk)
                }
            }
            state.errorMessage?.let { message ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF1E8DC)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(message, Modifier.padding(14.dp), color = TaskMuted, fontSize = 13.sp, lineHeight = 19.sp)
                }
                Spacer(Modifier.height(10.dp))
            }
            if (state.isLoading) {
                Column(Modifier.fillMaxWidth().padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = TaskInk)
                    Spacer(Modifier.height(10.dp))
                    Text("Syncing with your school account…", color = TaskMuted, fontSize = 12.sp)
                }
            } else if (role == "STUDENT") {
                val feed = state.studentFeed
                if (feed != null) {
                    val counts = feed.toDo
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CountCard("Overdue", counts?.overdue ?: 0, Modifier.weight(1f))
                        CountCard("Due soon", counts?.dueSoon ?: 0, Modifier.weight(1f))
                        CountCard("Submitted", counts?.submitted ?: 0, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    if (feed.tasks.isEmpty()) {
                        EmptyTasks("You are all caught up. No published tasks are currently available.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(feed.tasks, key = { it.id }) { task -> StudentTaskCard(task) }
                        }
                    }
                } else if (state.errorMessage == null) {
                    EmptyTasks("Your assignments and quizzes will appear here.")
                }
            } else {
                val feed = state.facultyFeed
                if (feed != null) {
                    val counts = feed.counts
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CountCard("To grade", counts?.awaitingGrading ?: 0, Modifier.weight(1f))
                        CountCard("Missing", counts?.missing ?: 0, Modifier.weight(1f))
                        CountCard("Published", counts?.published ?: 0, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    if (feed.tasks.isEmpty()) {
                        EmptyTasks("No tasks have been created for your assigned teaching loads.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(feed.tasks, key = { it.id }) { task -> FacultyTaskCard(task) }
                        }
                    }
                } else if (state.errorMessage == null) {
                    EmptyTasks("Your task centre will appear here.")
                }
            }
        }
    }
}

@Composable
private fun CountCard(label: String, count: Int, modifier: Modifier = Modifier) {
    Card(
        modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(13.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(count.toString(), color = TaskInk, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text(label, color = TaskMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun StudentTaskCard(task: StudentTaskDto) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(task.kind.orEmpty().replace('_', ' ').ifBlank { "ASSIGNMENT" },
                    color = TaskGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                StatusLabel(task.bucket ?: task.status ?: "UPCOMING")
            }
            Text(task.title, color = TaskInk, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp)
            Text(listOfNotNull(task.subjectCode, task.sectionName, task.termCode).joinToString(" • "),
                color = TaskMuted, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Due " + (task.dueAt?.take(10) ?: "No due date"), color = TaskMuted, fontSize = 11.sp)
                Text(
                    if (task.questionCount > 0) task.questionCount.toString() + " questions"
                    else (task.maxScore?.toString() ?: "—") + " pts",
                    color = TaskMuted, fontSize = 11.sp
                )
            }
            if (task.score != null) {
                Text("Score: " + task.score, color = TaskInk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
            if (task.isLate) Text("Submitted late", color = Color(0xFF9C4B38), fontSize = 11.sp)
        }
    }
}

@Composable
private fun FacultyTaskCard(task: FacultyTaskDto) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(task.kind.orEmpty().replace('_', ' ').ifBlank { "TASK" },
                    color = TaskGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                StatusLabel(task.status ?: "DRAFT")
            }
            Text(task.title, color = TaskInk, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(listOfNotNull(task.subjectCode, task.sectionName, task.gradeLevel, task.termCode).joinToString(" • "),
                color = TaskMuted, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Due " + (task.dueAt?.take(10) ?: "No due date"), color = TaskMuted, fontSize = 11.sp)
                Text(task.submitted.toString() + "/" + task.enrolled + " submitted", color = TaskMuted, fontSize = 11.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(task.toGrade.toString() + " to grade", color = TaskInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(task.missing.toString() + " missing",
                    color = if (task.missing > 0) Color(0xFF9C4B38) else TaskMuted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun StatusLabel(value: String) {
    val tone = when (value.uppercase()) {
        "OVERDUE" -> Color(0xFF9C4B38)
        "SUBMITTED", "GRADED", "EXCUSED", "PUBLISHED" -> Color(0xFF527356)
        "DRAFT" -> TaskMuted
        else -> TaskGold
    }
    Surface(color = tone.copy(alpha = 0.10f), shape = RoundedCornerShape(30.dp)) {
        Text(
            value.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
            Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            color = tone, fontSize = 10.sp, fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EmptyTasks(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.Assignment, contentDescription = null, tint = TaskGold)
            Text("No task items", color = TaskInk, fontWeight = FontWeight.SemiBold)
            Text(message, color = TaskMuted, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}
