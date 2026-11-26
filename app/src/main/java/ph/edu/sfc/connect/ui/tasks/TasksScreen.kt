package ph.edu.sfc.connect.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.io.ByteArrayOutputStream
import ph.edu.sfc.connect.data.remote.tasks.FacultyTaskDto
import ph.edu.sfc.connect.data.remote.tasks.FacultyTaskLoadDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskQuestionDto

private val TaskInk = Color(0xFF3F2A20)
private val TaskMuted = Color(0xFF735541)
private val TaskPaper = Color(0xFFF8F5EF)
private val TaskGold = Color(0xFFB68D4E)

@Composable
fun TasksScreen(viewModel: TasksViewModel, role: String) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showCreateFacultyTask by remember { mutableStateOf(false) }
    var taskAwaitingPublishConfirmation by remember { mutableStateOf<String?>(null) }
    var taskAwaitingArchiveConfirmation by remember { mutableStateOf<String?>(null) }
    var taskAwaitingUnarchiveConfirmation by remember { mutableStateOf<String?>(null) }
    var taskAwaitingDuplicateConfirmation by remember { mutableStateOf<String?>(null) }
    var uploadTargetQuestionId by remember { mutableStateOf<String?>(null) }
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val mimeType = context.contentResolver.getType(uri)?.lowercase().orEmpty()
            val extension = when (mimeType) {
                "image/jpeg" -> "jpg"
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> null
            }
            if (extension == null) {
                viewModel.setTaskAttachmentError("Choose a JPEG, PNG or WebP image. Other file types are not accepted by the current school media API.")
            } else {
                val bytes = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            if (output.size() + count > 5 * 1024 * 1024) {
                                throw IllegalArgumentException("Images must be 5 MB or smaller.")
                            }
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    } ?: throw IllegalStateException("Unable to read the selected image.")
                }.getOrElse { error ->
                    viewModel.setTaskAttachmentError(error.message ?: "Unable to read the selected image.")
                    null
                }
                if (bytes != null) {
                    viewModel.uploadStudentTaskImage(
                        fileName = "task-image-${System.currentTimeMillis()}.$extension",
                        mimeType = mimeType,
                        bytes = bytes,
                        targetQuestionId = uploadTargetQuestionId
                    )
                }
            }
        }
    }
    fun openImagePicker(questionId: String? = null) {
        uploadTargetQuestionId = questionId
        imagePicker.launch("image/*")
    }

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(state.facultyActionMessage) {
        if (state.facultyActionMessage?.startsWith("Draft created") == true) {
            showCreateFacultyTask = false
        }
    }

    if (state.selectedGradingTaskId != null) {
        FacultyTaskGradingQueueScreen(
            state = state,
            onBack = viewModel::closeFacultyGradingQueue,
            onRefresh = viewModel::refreshFacultyGradingQueue,
            onGrade = { submissionId, score, feedback, returnToLearner, questionScores, questionFeedback ->
                state.selectedGradingTaskId?.let { taskId ->
                    viewModel.gradeFacultySubmission(
                        taskId,
                        submissionId,
                        score,
                        feedback,
                        returnToLearner,
                        questionScores,
                        questionFeedback
                    )
                }
            }
        )
        return
    }

    if (state.selectedFacultyBoardTaskId != null) {
        FacultyTaskBoardScreen(
            state = state,
            onBack = viewModel::closeFacultyTaskBoard,
            onRefresh = viewModel::refreshFacultyTaskBoard,
            onOpenGrading = viewModel::openFacultyGradingQueue
        )
        return
    }

    if (role == "STUDENT" && state.selectedStudentTaskId != null) {
        StudentTaskDetailScreen(
            state = state,
            onBack = viewModel::closeStudentTask,
            onRetryHistory = viewModel::retryStudentTaskSubmissionHistory,
            onStart = viewModel::startStudentTask,
            onTextResponseChange = viewModel::updateTextResponse,
            onAnswerChange = viewModel::updateAnswer,
            onPickImage = ::openImagePicker,
            onRemoveImage = viewModel::removeStudentTaskImage,
            onSave = viewModel::saveStudentTaskProgress,
            onSubmit = viewModel::submitStudentTask
        )
        return
    }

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
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (role in setOf("FACULTY", "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")) {
                    Button(
                        onClick = {
                            viewModel.clearFacultyActionMessages()
                            showCreateFacultyTask = true
                        },
                        enabled = !state.isLoading && state.facultyLoads.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = TaskInk)
                    ) { Text("Create task") }
                }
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
            if (role in setOf("FACULTY", "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")) {
                state.facultyActionError?.let { message ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8E8E4)), shape = RoundedCornerShape(13.dp)) {
                        Text(message, Modifier.padding(12.dp), color = Color(0xFF8F332B), fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }
                state.facultyActionMessage?.let { message ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF1E8)), shape = RoundedCornerShape(13.dp)) {
                        Text(message, Modifier.padding(12.dp), color = Color(0xFF466B4A), fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }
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
                            items(feed.tasks, key = { it.id }) { task -> StudentTaskCard(task) { viewModel.openStudentTask(task.id) } }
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
                        EmptyTasks("No tasks have been created for your assigned teaching loads. Create a draft for one of your teaching loads.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(feed.tasks, key = { it.id }) { task ->
                                FacultyTaskCard(
                                    task = task,
                                    onOpen = { viewModel.openFacultyTaskBoard(task.id) },
                                    isPublishing = state.publishingFacultyTaskId == task.id,
                                    isBusy = state.taskLifecycleActionId == task.id,
                                    onPublish = if (task.status.equals("DRAFT", ignoreCase = true)) {
                                        { taskAwaitingPublishConfirmation = task.id }
                                    } else null,
                                    onEdit = { viewModel.openFacultyTaskEdit(task.id) },
                                    onDuplicate = { taskAwaitingDuplicateConfirmation = task.id },
                                    onArchive = { taskAwaitingArchiveConfirmation = task.id },
                                    onUnarchive = { taskAwaitingUnarchiveConfirmation = task.id }
                                )
                            }
                        }
                    }
                } else if (state.errorMessage == null) {
                    EmptyTasks("Your task centre will appear here.")
                }
                if (state.facultyLoads.isEmpty() && !state.isLoadingFacultyLoads) {
                    Text("No teaching loads are assigned to this account. Task authoring is available only for your own assigned classes.", color = TaskMuted, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
    }

    if (showCreateFacultyTask) {
        CreateFacultyTaskDialog(
            loads = state.facultyLoads,
            isCreating = state.isCreatingFacultyTask,
            errorMessage = state.facultyActionError,
            onDismiss = { if (!state.isCreatingFacultyTask) showCreateFacultyTask = false },
            onCreate = { loadId, kind, title, instructions, component, mode, maxScore ->
                viewModel.createFacultyTask(loadId, kind, title, instructions, component, mode, maxScore)
            }
        )
    }

    if (state.isLoadingFacultyTaskDetail) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Loading task details", color = TaskInk, fontWeight = FontWeight.Bold) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = TaskGold, modifier = Modifier.height(22.dp))
                    Text("Checking the task and assigned teaching-load permissions…", color = TaskMuted, fontSize = 13.sp)
                }
            },
            confirmButton = {},
            containerColor = Color.White
        )
    }

    state.editingFacultyTaskDetail?.let { detail ->
        EditFacultyTaskDialog(
            detail = detail,
            isSaving = state.isUpdatingFacultyTask,
            errorMessage = state.facultyActionError,
            onDismiss = viewModel::closeFacultyTaskEdit,
            onSave = { title, instructions, component, mode, maxScore ->
                viewModel.updateFacultyTask(title, instructions, component, mode, maxScore)
            }
        )
    }

    taskAwaitingDuplicateConfirmation?.let { taskId ->
        AlertDialog(
            onDismissRequest = { if (state.taskLifecycleActionId == null) taskAwaitingDuplicateConfirmation = null },
            title = { Text("Duplicate this task?", color = TaskInk, fontWeight = FontWeight.Bold) },
            text = { Text("A new draft copy will be created with its questions and answer key. Existing learner submissions will not be copied.", color = TaskMuted, fontSize = 13.sp) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.duplicateFacultyTask(taskId)
                        taskAwaitingDuplicateConfirmation = null
                    },
                    enabled = state.taskLifecycleActionId == null
                ) { Text("Create copy", color = TaskInk, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { taskAwaitingDuplicateConfirmation = null }, enabled = state.taskLifecycleActionId == null) {
                    Text("Cancel", color = TaskMuted)
                }
            },
            containerColor = Color.White
        )
    }

    taskAwaitingArchiveConfirmation?.let { taskId ->
        AlertDialog(
            onDismissRequest = { if (state.taskLifecycleActionId == null) taskAwaitingArchiveConfirmation = null },
            title = { Text("Archive this task?", color = TaskInk, fontWeight = FontWeight.Bold) },
            text = { Text("Archiving removes the task from active work while keeping its submissions and grading history in the school record. This does not delete learner records.", color = TaskMuted, fontSize = 13.sp) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.archiveFacultyTask(taskId)
                        taskAwaitingArchiveConfirmation = null
                    },
                    enabled = state.taskLifecycleActionId == null
                ) { Text("Archive task", color = TaskInk, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { taskAwaitingArchiveConfirmation = null }, enabled = state.taskLifecycleActionId == null) {
                    Text("Cancel", color = TaskMuted)
                }
            },
            containerColor = Color.White
        )
    }

    taskAwaitingUnarchiveConfirmation?.let { taskId ->
        AlertDialog(
            onDismissRequest = { if (state.taskLifecycleActionId == null) taskAwaitingUnarchiveConfirmation = null },
            title = { Text("Restore this task?", color = TaskInk, fontWeight = FontWeight.Bold) },
            text = { Text("The task will return to draft status. Review its details before publishing it again.", color = TaskMuted, fontSize = 13.sp) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.unarchiveFacultyTask(taskId)
                        taskAwaitingUnarchiveConfirmation = null
                    },
                    enabled = state.taskLifecycleActionId == null
                ) { Text("Restore draft", color = TaskInk, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { taskAwaitingUnarchiveConfirmation = null }, enabled = state.taskLifecycleActionId == null) {
                    Text("Cancel", color = TaskMuted)
                }
            },
            containerColor = Color.White
        )
    }

    taskAwaitingPublishConfirmation?.let { taskId ->
        AlertDialog(
            onDismissRequest = { if (state.publishingFacultyTaskId == null) taskAwaitingPublishConfirmation = null },
            title = { Text("Publish this task?", color = TaskInk, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Publishing makes this task available to eligible learners in the selected class. Check the title, instructions, submission mode and score first. Quiz authoring is not yet available in this app.",
                    color = TaskMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.publishFacultyTask(taskId)
                        taskAwaitingPublishConfirmation = null
                    },
                    enabled = state.publishingFacultyTaskId == null
                ) { Text(if (state.publishingFacultyTaskId == taskId) "Publishing…" else "Publish", color = TaskInk, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { taskAwaitingPublishConfirmation = null }, enabled = state.publishingFacultyTaskId == null) {
                    Text("Review first", color = TaskMuted)
                }
            },
            containerColor = Color.White
        )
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
private fun StudentTaskCard(task: StudentTaskDto, onClick: () -> Unit) {
    Card(
        modifier = Modifier.clickable(onClick = onClick),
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
private fun FacultyTaskCard(
    task: FacultyTaskDto,
    onOpen: () -> Unit,
    isPublishing: Boolean = false,
    isBusy: Boolean = false,
    onPublish: (() -> Unit)? = null,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onArchive: () -> Unit,
    onUnarchive: () -> Unit
) {
    Card(
        onClick = onOpen,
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
            if (onPublish != null && task.status.equals("DRAFT", ignoreCase = true)) {
                Button(
                    onClick = onPublish,
                    enabled = !isPublishing && !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = TaskInk)
                ) { Text(if (isPublishing) "Publishing…" else "Review & publish") }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!task.status.equals("ARCHIVED", ignoreCase = true)) {
                    TextButton(onClick = onEdit, enabled = !isBusy && !isPublishing) {
                        Text("Edit", color = TaskInk)
                    }
                }
                TextButton(onClick = onDuplicate, enabled = !isBusy && !isPublishing) {
                    Text(if (isBusy) "Working…" else "Duplicate", color = TaskMuted)
                }
                if (task.status.equals("ARCHIVED", ignoreCase = true)) {
                    TextButton(onClick = onUnarchive, enabled = !isBusy) {
                        Text("Restore", color = TaskInk)
                    }
                } else {
                    TextButton(onClick = onArchive, enabled = !isBusy && !isPublishing) {
                        Text("Archive", color = Color(0xFF9C4B38))
                    }
                }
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


@Composable
private fun StudentTaskDetailScreen(
    state: TasksUiState,
    onBack: () -> Unit,
    onRetryHistory: () -> Unit,
    onStart: () -> Unit,
    onTextResponseChange: (String) -> Unit,
    onAnswerChange: (String, TaskAnswerDraft) -> Unit,
    onPickImage: (String?) -> Unit,
    onRemoveImage: (String?, String) -> Unit,
    onSave: () -> Unit,
    onSubmit: () -> Unit
) {
    var showSubmitConfirmation by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val detail = state.studentTaskDetail
    val latestAttempt = state.submissionHistory?.attempts?.firstOrNull()
    val activeAttempt = detail?.submission?.status?.equals("IN_PROGRESS", ignoreCase = true) == true
    var remainingSeconds by androidx.compose.runtime.remember(detail?.submission?.expiresAt) {
        androidx.compose.runtime.mutableStateOf<Long?>(null)
    }
    var autoSubmitTriggered by androidx.compose.runtime.remember(detail?.submission?.expiresAt) {
        androidx.compose.runtime.mutableStateOf(false)
    }

    LaunchedEffect(
        detail?.submission?.expiresAt,
        activeAttempt,
        state.isAutosaving,
        state.isSubmittingTask,
        state.isUploadingAttachment,
        state.isHistoryReady
    ) {
        val expiresAt = detail?.submission?.expiresAt
        if (!activeAttempt || !state.isHistoryReady || expiresAt.isNullOrBlank()) {
            remainingSeconds = null
            return@LaunchedEffect
        }
        val deadlineMillis = runCatching {
            java.time.Instant.parse(expiresAt).toEpochMilli()
        }.getOrNull() ?: return@LaunchedEffect

        while (true) {
            val seconds = ((deadlineMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            remainingSeconds = seconds
            if (seconds == 0L) {
                // The API decides whether this is late or auto-submitted. Wait
                // for any autosave request to finish before sending the final body.
                if (!autoSubmitTriggered && !state.isAutosaving && !state.isSubmittingTask && !state.isUploadingAttachment) {
                    autoSubmitTriggered = true
                    onSubmit()
                }
                break
            }
            delay(1000L)
        }
    }

    val noDigitalSubmission = detail?.task?.submissionMode?.equals("NONE", ignoreCase = true) == true ||
        detail?.task?.submissionMode?.equals("PAPER", ignoreCase = true) == true

    Surface(Modifier.fillMaxSize(), color = TaskPaper) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("LEARNING", color = TaskMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Text("Task details", color = TaskInk, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onBack,
                    enabled = !state.isAutosaving && !state.isSubmittingTask && !state.isStartingTask && !state.isUploadingAttachment
                ) { Text(if (state.isAutosaving) "Saving…" else "Back", color = TaskInk) }
            }

            state.detailErrorMessage?.let { message ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8E8E4)), shape = RoundedCornerShape(13.dp)) {
                    Text(message, Modifier.padding(13.dp), color = Color(0xFF8F332B), fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
            state.taskStatusMessage?.let { message ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF1E8)), shape = RoundedCornerShape(13.dp)) {
                    Text(message, Modifier.padding(13.dp), color = Color(0xFF466B4A), fontSize = 12.sp, lineHeight = 18.sp)
                }
            }

            if (state.isDetailLoading || state.isHistoryLoading) {
                Column(Modifier.fillMaxWidth().padding(34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = TaskInk)
                    Text(
                        if (state.isDetailLoading) "Opening your task…" else "Restoring your saved answers…",
                        Modifier.padding(top = 10.dp),
                        color = TaskMuted,
                        fontSize = 12.sp
                    )
                }
            } else if (detail == null) {
                EmptyTasks(state.detailErrorMessage ?: "Task details could not be loaded. Go back and try again.")
            } else if (!state.isHistoryReady) {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(15.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("Your saved attempt could not be restored.", color = TaskInk, fontWeight = FontWeight.SemiBold)
                        Text(
                            state.detailErrorMessage ?: "Reconnect to the school service and retry before editing or submitting.",
                            color = TaskMuted,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                        Button(
                            onClick = onRetryHistory,
                            colors = ButtonDefaults.buttonColors(containerColor = TaskInk)
                        ) { Text("Retry loading saved answers") }
                    }
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(detail.task.kind.orEmpty().replace('_', ' ').ifBlank { "TASK" }, color = TaskGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            val status = detail.submission?.status ?: latestAttempt?.status ?: if (detail.timing?.open == true) "UPCOMING" else "CLOSED"
                            StatusLabel(status)
                        }
                        Text(detail.task.title, color = TaskInk, fontSize = 21.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp)
                        Text(
                            listOfNotNull(detail.task.subjectCode, detail.task.subjectName, detail.task.sectionName).joinToString(" • "),
                            color = TaskMuted,
                            fontSize = 12.sp
                        )
                        detail.task.instructions?.takeIf { it.isNotBlank() }?.let {
                            Text(it, color = TaskInk, fontSize = 14.sp, lineHeight = 21.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Due " + (detail.task.dueAt?.take(10) ?: "No due date"), color = TaskMuted, fontSize = 11.sp)
                            Text((detail.task.maxScore?.toString() ?: "—") + " pts", color = TaskMuted, fontSize = 11.sp)
                        }
                        detail.task.timeLimitMinutes?.let {
                            Text("Time limit: " + it + " minutes", color = TaskMuted, fontSize = 11.sp)
                        }
                        detail.submission?.expiresAt?.let {
                            Text("Attempt deadline (school server): " + it, color = Color(0xFF8F4F2A), fontSize = 11.sp)
                        }
                        remainingSeconds?.let { seconds ->
                            val minutesPart = seconds / 60L
                            val secondsPart = seconds % 60L
                            Text(
                                if (seconds == 0L) {
                                    if (state.isAutosaving) "Time expired — finishing the latest save before submission…"
                                    else "Time expired — submitting your saved work…"
                                } else {
                                    "Time remaining: ${minutesPart}m ${secondsPart.toString().padStart(2, '0')}s"
                                },
                                color = if (seconds <= 60L) Color(0xFF9C4B38) else TaskMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (detail.timing?.late == true) {
                            Text("Late submission may receive a " + detail.timing.penaltyPercent + "% penalty.", color = Color(0xFF9C4B38), fontSize = 11.sp)
                        }
                        if (detail.timing?.open == false) {
                            Text(detail.timing.reason ?: "This task is not currently accepting work.", color = Color(0xFF9C4B38), fontSize = 12.sp)
                        }
                        if (detail.excused) {
                            Text("This task has been excused for your account.", color = TaskMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                when {
                    detail.excused -> Unit
                    noDigitalSubmission -> {
                        Text(
                            if (detail.task.submissionMode.equals("PAPER", ignoreCase = true)) {
                                "This task is submitted on paper and is recorded by your teacher."
                            } else {
                                "This task does not require a digital submission."
                            },
                            color = TaskMuted,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                    activeAttempt -> {
                        if (detail.task.submissionMode.equals("TEXT", ignoreCase = true)) {
                            OutlinedTextField(
                                value = state.textResponse,
                                onValueChange = onTextResponseChange,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Your written response") },
                                minLines = 5,
                                enabled = !state.isSubmittingTask
                            )
                        }
                        detail.questions.sortedBy { it.order }.forEach { question ->
                            StudentTaskQuestionCard(
                                question = question,
                                draft = state.answerDrafts[question.id] ?: TaskAnswerDraft(),
                                enabled = !state.isSubmittingTask && !state.isUploadingAttachment && !state.isAutosaving,
                                onChange = { onAnswerChange(question.id, it) },
                                onPickImage = { onPickImage(question.id) },
                                onRemoveImage = { assetId -> onRemoveImage(question.id, assetId) }
                            )
                        }
                        if (detail.task.submissionMode.equals("FILE", ignoreCase = true)) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBF5)),
                                shape = RoundedCornerShape(13.dp)
                            ) {
                                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text("Image attachments", color = TaskInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(
                                        "Attach JPEG, PNG or WebP images up to 5 MB each. PDF and Office documents are not accepted by the current school media API.",
                                        color = TaskMuted,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )
                                    if (state.attachmentIds.isEmpty()) {
                                        Text("No images attached yet.", color = TaskMuted, fontSize = 11.sp)
                                    } else {
                                        state.attachmentIds.forEachIndexed { index, assetId ->
                                            Row(
                                                Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("Image ${index + 1}", color = TaskInk, fontSize = 12.sp)
                                                TextButton(
                                                    onClick = { onRemoveImage(null, assetId) },
                                                    enabled = !state.isAutosaving && !state.isUploadingAttachment
                                                ) { Text("Remove", color = Color(0xFF9C4B38)) }
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onPickImage(null) },
                                        enabled = !state.isUploadingAttachment && !state.isSubmittingTask && !state.isAutosaving,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (state.isUploadingAttachment) "Uploading image…" else "Add image", color = TaskInk)
                                    }
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onSave,
                                modifier = Modifier.weight(1f),
                                enabled = !state.isAutosaving && !state.isSubmittingTask
                            ) {
                                Text(if (state.isAutosaving) "Saving…" else "Save progress", color = TaskInk)
                            }
                            Button(
                                onClick = { showSubmitConfirmation = true },
                                modifier = Modifier.weight(1f),
                                // Let the server decide late/timed-out submission policy. The API may accept
                                // the last autosaved answers after a timer expires.
                                enabled = !state.isAutosaving && !state.isSubmittingTask && !state.isUploadingAttachment,
                                colors = ButtonDefaults.buttonColors(containerColor = TaskInk)
                            ) {
                                Text(if (state.isSubmittingTask) "Submitting…" else "Submit work")
                            }
                        }
                        if (state.isAutosaving) {
                            Text("Saving your latest changes…", color = TaskMuted, fontSize = 11.sp)
                        } else {
                            Text("Your answers are saved automatically after you pause typing. You can also save progress now.", color = TaskMuted, fontSize = 11.sp, lineHeight = 16.sp)
                        }
                    }
                    detail.submission == null && (latestAttempt == null || detail.task.allowResubmit) -> {
                        if (detail.task.submissionMode.equals("FILE", ignoreCase = true)) {
                            Text(
                                "You can attach images after starting this task. Only JPEG, PNG and WebP are currently accepted.",
                                color = TaskMuted,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                        Button(
                            onClick = onStart,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            enabled = detail.timing?.open == true && !state.isStartingTask && !state.isUploadingAttachment && !noDigitalSubmission,
                            colors = ButtonDefaults.buttonColors(containerColor = TaskInk)
                        ) {
                            Text(if (state.isStartingTask) "Starting…" else if (latestAttempt != null) "Start another attempt" else "Start task")
                        }
                    }
                    else -> {
                        latestAttempt?.let { attempt ->
                            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(15.dp)) {
                                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("Latest attempt: " + (attempt.status ?: "SUBMITTED"), color = TaskInk, fontWeight = FontWeight.Bold)
                                    Text("Score: " + (attempt.score?.toString() ?: "Pending") + " / " + (attempt.maxScore?.toString() ?: detail.task.maxScore?.toString() ?: "—"), color = TaskMuted, fontSize = 12.sp)
                                    attempt.feedback?.takeIf { it.isNotBlank() }?.let { Text(it, color = TaskInk, fontSize = 13.sp, lineHeight = 19.sp) }
                                    attempt.submittedAt?.let { Text("Submitted: " + it, color = TaskMuted, fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                }

                state.submissionHistory?.attempts?.takeIf { it.isNotEmpty() }?.let { attempts ->
                    Text("ATTEMPT HISTORY", color = TaskMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    attempts.forEach { attempt ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(13.dp)) {
                            Row(Modifier.fillMaxWidth().padding(13.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Attempt " + attempt.attempt + " • " + (attempt.status ?: "UNKNOWN"), color = TaskInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    attempt.submittedAt?.let { Text(it, color = TaskMuted, fontSize = 10.sp) }
                                }
                                Text(attempt.score?.toString() ?: "Pending", color = TaskInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSubmitConfirmation) {
        AlertDialog(
            onDismissRequest = { showSubmitConfirmation = false },
            title = { Text("Submit this work?", color = TaskInk, fontWeight = FontWeight.Bold) },
            text = { Text("Your work will be recorded by the school server. You may only submit again when the task allows another attempt or resubmission.", color = TaskMuted) },
            confirmButton = {
                TextButton(onClick = {
                    showSubmitConfirmation = false
                    onSubmit()
                }) { Text("Submit", color = TaskInk, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirmation = false }) { Text("Review work", color = TaskMuted) }
            },
            containerColor = Color.White
        )
    }
}

@Composable
private fun StudentTaskQuestionCard(
    question: StudentTaskQuestionDto,
    draft: TaskAnswerDraft,
    enabled: Boolean,
    onChange: (TaskAnswerDraft) -> Unit,
    onPickImage: () -> Unit,
    onRemoveImage: (String) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(15.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Question " + question.order + " • " + question.points + " pts" + if (question.required) " • Required" else "",
                color = TaskGold,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Text(question.prompt, color = TaskInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)
            when (question.type.uppercase()) {
                "MULTIPLE_CHOICE", "TRUE_FALSE" -> question.options.forEach { option ->
                    OutlinedButton(
                        onClick = { onChange(draft.copy(selectedOptionIds = listOf(option.id))) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (option.id in draft.selectedOptionIds) Color(0xFFF1E5CF) else Color.White
                        )
                    ) {
                        Text(option.label, color = TaskInk)
                    }
                }
                "MULTIPLE_ANSWER" -> question.options.forEach { option ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = option.id in draft.selectedOptionIds,
                            onCheckedChange = { checked ->
                                val ids = if (checked) draft.selectedOptionIds + option.id
                                else draft.selectedOptionIds - option.id
                                onChange(draft.copy(selectedOptionIds = ids))
                            },
                            enabled = enabled
                        )
                        Text(option.label, color = TaskInk, fontSize = 13.sp)
                    }
                }
                "NUMBER" -> OutlinedTextField(
                    value = draft.numericAnswer?.toString().orEmpty(),
                    onValueChange = { raw ->
                        onChange(draft.copy(numericAnswer = raw.toDoubleOrNull()))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Numeric answer") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    enabled = enabled,
                    singleLine = true
                )
                "SHORT_TEXT", "LONG_TEXT", "ESSAY" -> OutlinedTextField(
                    value = draft.textAnswer.orEmpty(),
                    onValueChange = { onChange(draft.copy(textAnswer = it)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Your answer") },
                    minLines = if (question.type.equals("ESSAY", ignoreCase = true)) 4 else 2,
                    enabled = enabled
                )
                "FILE_UPLOAD" -> Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        "Attach JPEG, PNG or WebP image(s), up to 5 MB each.",
                        color = TaskMuted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    if (draft.fileAssetIds.isEmpty()) {
                        Text("No images attached yet.", color = TaskMuted, fontSize = 11.sp)
                    } else {
                        draft.fileAssetIds.forEachIndexed { index, assetId ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Image ${index + 1}", color = TaskInk, fontSize = 12.sp)
                                TextButton(
                                    onClick = { onRemoveImage(assetId) },
                                    enabled = enabled
                                ) { Text("Remove", color = Color(0xFF9C4B38)) }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onPickImage,
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add image", color = TaskInk) }
                }
                else -> Text("This question type is not supported in the mobile answer editor yet.", color = TaskMuted, fontSize = 12.sp)
            }
        }
    }
}



@Composable
private fun EditFacultyTaskDialog(
    detail: ph.edu.sfc.connect.data.remote.tasks.FacultyTaskAuthorDetailDto,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    val task = detail.task
    var title by remember(task.id) { mutableStateOf(task.title) }
    var instructions by remember(task.id) { mutableStateOf(task.instructions.orEmpty()) }
    var component by remember(task.id) { mutableStateOf(task.component ?: "WW") }
    var mode by remember(task.id) { mutableStateOf(task.submissionMode ?: "TEXT") }
    var maxScore by remember(task.id) { mutableStateOf(task.maxScore?.toString() ?: "100") }
    val components = listOf("WW", "PT", "QA", "FINAL")
    val modes = listOf("TEXT", "FILE", "PAPER", "NONE", "ONLINE")

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Edit task details", color = TaskInk, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "The school API protects submitted work. Some fields may be locked after learners have started.",
                    color = TaskMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Text("Task: ${task.title}", color = TaskMuted, fontSize = 11.sp)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(200) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Title") },
                    singleLine = true,
                    enabled = !isSaving
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it.take(8000) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Instructions") },
                    minLines = 3,
                    enabled = !isSaving
                )
                TaskChoiceField(
                    label = "Grading component",
                    value = component,
                    options = components.map { it to it },
                    enabled = !isSaving,
                    onSelected = { component = it }
                )
                TaskChoiceField(
                    label = "Submission method",
                    value = mode,
                    options = modes.map { it to it.replace('_', ' ').lowercase().replaceFirstChar { ch -> ch.uppercase() } },
                    enabled = !isSaving,
                    onSelected = { mode = it }
                )
                if (!task.kind.equals("QUIZ", ignoreCase = true)) {
                    OutlinedTextField(
                        value = maxScore,
                        onValueChange = { raw ->
                            if (raw.length <= 8 && raw.all { it.isDigit() || it == '.' }) maxScore = raw
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Maximum score") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        enabled = !isSaving
                    )
                } else {
                    Text("Quiz maximum score is computed from its questions.", color = TaskMuted, fontSize = 11.sp)
                }
                if (errorMessage != null) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8E8E4)), shape = RoundedCornerShape(12.dp)) {
                        Text(errorMessage, Modifier.padding(11.dp), color = Color(0xFF8F332B), fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, instructions, component, mode, maxScore) },
                enabled = !isSaving && title.isNotBlank()
            ) { Text(if (isSaving) "Saving…" else "Save changes", color = TaskInk, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancel", color = TaskMuted) }
        },
        containerColor = Color.White
    )
}

@Composable
private fun CreateFacultyTaskDialog(
    loads: List<ph.edu.sfc.connect.data.remote.tasks.FacultyTaskLoadDto>,
    isCreating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onCreate: (
        loadId: String,
        kind: String,
        title: String,
        instructions: String,
        component: String,
        submissionMode: String,
        maxScore: String
    ) -> Unit
) {
    var selectedLoadId by remember(loads) {
        mutableStateOf(loads.firstOrNull()?.id.orEmpty())
    }
    var kind by remember { mutableStateOf("ASSIGNMENT") }
    var title by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var component by remember(selectedLoadId, loads) {
        mutableStateOf(
            if (loads.firstOrNull { it.id == selectedLoadId }?.isBasicEd == false) "FINAL" else "WW"
        )
    }
    var submissionMode by remember { mutableStateOf("TEXT") }
    var maxScore by remember { mutableStateOf("100") }

    val load = loads.firstOrNull { it.id == selectedLoadId }
    val components = if (load?.isBasicEd == false) listOf("FINAL") else listOf("WW", "PT", "QA")
    val effectiveComponent = component.takeIf { it in components } ?: components.first()

    AlertDialog(
        onDismissRequest = { if (!isCreating) onDismiss() },
        title = { Text("Create task draft", color = TaskInk, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Text(
                    "The server will allow creation only for a teaching load assigned to your account.",
                    color = TaskMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                TaskChoiceField(
                    label = "Assigned class / subject",
                    value = load?.let { "${it.subjectCode} • ${it.sectionName} • ${it.termCode}" } ?: "No assigned load",
                    options = loads.map { it.id to "${it.subjectCode} • ${it.sectionName} • ${it.termCode}" },
                    enabled = !isCreating,
                    onSelected = { selectedLoadId = it }
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(200) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Task title") },
                    singleLine = true,
                    enabled = !isCreating
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it.take(8000) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Instructions (optional)") },
                    minLines = 3,
                    enabled = !isCreating
                )
                TaskChoiceField(
                    label = "Task type",
                    value = kind,
                    options = listOf(
                        "ASSIGNMENT" to "Assignment",
                        "ACTIVITY" to "Activity",
                        "PROJECT" to "Project"
                    ),
                    enabled = !isCreating,
                    onSelected = {
                        kind = it
                        submissionMode = if (it == "PROJECT") "FILE" else "TEXT"
                    }
                )
                TaskChoiceField(
                    label = "Submission method",
                    value = submissionMode,
                    options = listOf(
                        "TEXT" to "Online written response",
                        "FILE" to "Image/file submission (images only in mobile)",
                        "PAPER" to "Paper submission",
                        "NONE" to "No digital submission"
                    ),
                    enabled = !isCreating,
                    onSelected = { submissionMode = it }
                )
                TaskChoiceField(
                    label = "Grading component",
                    value = effectiveComponent,
                    options = components.map { it to it },
                    enabled = !isCreating,
                    onSelected = { component = it }
                )
                OutlinedTextField(
                    value = maxScore,
                    onValueChange = { raw ->
                        if (raw.length <= 8 && raw.all { it.isDigit() || it == '.' }) maxScore = raw
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Maximum score") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    enabled = !isCreating
                )
                if (errorMessage != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8E8E4)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(errorMessage, Modifier.padding(11.dp), color = Color(0xFF8F332B), fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }
                if (submissionMode == "FILE") {
                    Text(
                        "The current school API accepts JPEG, PNG and WebP images up to 5 MB. PDF and Office files are not supported by the current mobile upload flow.",
                        color = TaskMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
                if (kind == "PROJECT" && submissionMode == "NONE") {
                    Text("This project will not collect an online submission.", color = TaskMuted, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onCreate(selectedLoadId, kind, title, instructions, effectiveComponent, submissionMode, maxScore)
                },
                enabled = !isCreating && selectedLoadId.isNotBlank() && title.isNotBlank()
            ) {
                Text(if (isCreating) "Creating…" else "Create draft", color = TaskInk, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isCreating) {
                Text("Cancel", color = TaskMuted)
            }
        },
        containerColor = Color.White
    )
}

@Composable
private fun TaskChoiceField(
    label: String,
    value: String,
    options: List<Pair<String, String>>,
    enabled: Boolean,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = TaskMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        androidx.compose.material3.OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled
        ) {
            Text(options.firstOrNull { it.first == value }?.second ?: value, color = TaskInk)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.second) },
                    onClick = {
                        expanded = false
                        onSelected(option.first)
                    }
                )
            }
        }
    }
}


@Composable
private fun FacultyTaskBoardScreen(
    state: TasksUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenGrading: (String) -> Unit
) {
    val board = state.facultyTaskBoard
    Surface(Modifier.fillMaxSize(), color = TaskPaper) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onBack) { Text("‹  Task centre", color = TaskInk) }
                OutlinedButton(onClick = onRefresh, enabled = !state.isFacultyBoardLoading) {
                    Text("Refresh", color = TaskInk)
                }
            }
            if (state.isFacultyBoardLoading) {
                Column(
                    Modifier.fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = TaskInk)
                    Spacer(Modifier.height(10.dp))
                    Text("Loading class submissions…", color = TaskMuted, fontSize = 12.sp)
                }
            } else if (state.facultyBoardError != null) {
                EmptyTasks(state.facultyBoardError)
                OutlinedButton(onClick = onRefresh) { Text("Try again", color = TaskInk) }
            } else if (board != null) {
                Text("SUBMISSION BOARD", color = TaskMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text(board.task.title, color = TaskInk, fontSize = 23.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp)
                Text(
                    "${board.scope.subjectCode} • ${board.scope.sectionName} • ${board.scope.termCode}",
                    color = TaskMuted,
                    fontSize = 12.sp
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    CountCard("Submitted", board.counts.submitted, Modifier.weight(1f))
                    CountCard("Missing", board.counts.missing, Modifier.weight(1f))
                    CountCard("Ungraded", board.counts.ungraded, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    CountCard("Graded", board.counts.graded, Modifier.weight(1f))
                    CountCard("Late", board.counts.late, Modifier.weight(1f))
                    CountCard("Excused", board.counts.excused, Modifier.weight(1f))
                }
                Text(
                    "${board.rows.size} enrolled learners • ${board.task.maxScore ?: 0.0} points",
                    color = TaskMuted,
                    fontSize = 11.sp
                )
                OutlinedButton(
                    onClick = { onOpenGrading(board.task.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Review grading queue (${board.counts.ungraded})", color = TaskInk)
                }
                if (board.rows.isEmpty()) {
                    EmptyTasks("There are no enrolled learners in this class yet.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(board.rows, key = { it.studentId }) { row ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    Modifier.fillMaxWidth().padding(13.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(row.name, color = TaskInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        StatusLabel(row.status)
                                    }
                                    Text(
                                        listOfNotNull(row.lrn?.let { "LRN $it" }, row.submittedAt?.take(10)?.let { "Submitted $it" }).joinToString(" • ").ifBlank { "No submission recorded" },
                                        color = TaskMuted,
                                        fontSize = 11.sp
                                    )
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            when {
                                                row.excused -> "Excused"
                                                row.missing -> "Missing"
                                                row.needsGrading -> "Needs grading"
                                                row.score != null -> "Score: ${row.score} / ${board.task.maxScore ?: "—"}"
                                                else -> row.status.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
                                            },
                                            color = if (row.missing) Color(0xFF9C4B38) else TaskMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (row.isLate) Text("Late", color = Color(0xFF9C4B38), fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun FacultyTaskGradingQueueScreen(
    state: TasksUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onGrade: (String, String, String, Boolean, Map<String, String>, Map<String, String>) -> Unit
) {
    val queue = state.facultyGradingQueue
    Surface(Modifier.fillMaxSize(), color = TaskPaper) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) { Text("‹  Submission board", color = TaskInk) }
                OutlinedButton(onClick = onRefresh, enabled = !state.isGradingQueueLoading) {
                    Text("Refresh", color = TaskInk)
                }
            }
            if (state.isGradingQueueLoading) {
                Column(
                    Modifier.fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = TaskInk)
                    Spacer(Modifier.height(10.dp))
                    Text("Loading submissions for review…", color = TaskMuted, fontSize = 12.sp)
                }
            } else if (state.gradingQueueError != null) {
                EmptyTasks(state.gradingQueueError)
                OutlinedButton(onClick = onRefresh) { Text("Try again", color = TaskInk) }
            } else if (queue != null) {
                Text("GRADING QUEUE", color = TaskMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text(queue.task.title, color = TaskInk, fontSize = 23.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp)
                Text("${queue.queued} submission(s) require review • ${queue.task.maxScore} points maximum", color = TaskMuted, fontSize = 12.sp)
                state.gradeActionMessage?.let { message ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF1E8)), shape = RoundedCornerShape(12.dp)) {
                        Text(message, Modifier.padding(12.dp), color = Color(0xFF466B4A), fontSize = 12.sp)
                    }
                }
                state.gradeActionError?.let { message ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8E8E4)), shape = RoundedCornerShape(12.dp)) {
                        Text(message, Modifier.padding(12.dp), color = Color(0xFF8F332B), fontSize = 12.sp)
                    }
                }
                if (queue.items.isEmpty()) {
                    EmptyTasks("There are no submissions waiting for manual review.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(queue.items, key = { it.submissionId }) { item ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(15.dp)
                            ) {
                                Column(
                                    Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(item.name, color = TaskInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                            Text("Attempt ${item.attempt} • ${item.status.replace('_', ' ').lowercase()}", color = TaskMuted, fontSize = 11.sp)
                                        }
                                        if (item.isLate) StatusLabel("LATE")
                                    }
                                    Text(
                                        "Auto-scored: ${item.autoScore} • Manual points: ${item.manualPoints}",
                                        color = TaskMuted,
                                        fontSize = 11.sp
                                    )
                                    item.textResponse?.takeIf { it.isNotBlank() }?.let { response ->
                                        Text("Written response", color = TaskInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text(response, color = TaskMuted, fontSize = 13.sp, lineHeight = 19.sp)
                                    }
                                    if (item.attachmentIds.isNotEmpty()) {
                                        Text("${item.attachmentIds.size} task attachment(s) submitted", color = TaskMuted, fontSize = 11.sp)
                                    }
                                    var questionScores by remember(item.submissionId) {
                                        mutableStateOf(
                                            item.answers.mapNotNull { answer ->
                                                answer.awardedPoints?.let { answer.questionId to it.toString() }
                                            }.toMap()
                                        )
                                    }
                                    var questionFeedback by remember(item.submissionId) {
                                        mutableStateOf(
                                            item.answers.mapNotNull { answer ->
                                                answer.feedback?.let { answer.questionId to it }
                                            }.toMap()
                                        )
                                    }
                                    queue.questions.forEach { question ->
                                        val answer = item.answers.firstOrNull { it.questionId == question.id }
                                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Text(
                                                question.prompt,
                                                color = TaskInk,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            val selectedLabels = question.options
                                                .filter { it.id in answer?.selectedOptionIds.orEmpty() }
                                                .joinToString { it.label }
                                            val textAnswer = answer?.textAnswer
                                            val numericAnswer = answer?.numericAnswer
                                            val fileCount = answer?.fileAssetIds?.size ?: 0
                                            val response = when {
                                                !selectedLabels.isNullOrBlank() -> selectedLabels
                                                !textAnswer.isNullOrBlank() -> textAnswer
                                                numericAnswer != null -> numericAnswer.toString()
                                                fileCount > 0 -> "$fileCount file attachment(s)"
                                                else -> "No answer recorded"
                                            }
                                            Text(response, color = TaskMuted, fontSize = 12.sp, lineHeight = 17.sp)

                                            val requiresManualMark = answer != null && (
                                                question.type.equals("LONG_TEXT", ignoreCase = true) ||
                                                question.type.equals("FILE_UPLOAD", ignoreCase = true) ||
                                                answer.awardedPoints == null
                                            )
                                            if (requiresManualMark) {
                                                OutlinedTextField(
                                                    value = questionScores[question.id].orEmpty(),
                                                    onValueChange = {
                                                        questionScores = questionScores + (question.id to it)
                                                    },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    label = { Text("Points awarded (0–${question.points})") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    enabled = state.gradingSubmissionId == null
                                                )
                                                OutlinedTextField(
                                                    value = questionFeedback[question.id].orEmpty(),
                                                    onValueChange = {
                                                        questionFeedback = questionFeedback + (question.id to it)
                                                    },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    label = { Text("Feedback for this answer (optional)") },
                                                    minLines = 1,
                                                    maxLines = 3,
                                                    enabled = state.gradingSubmissionId == null
                                                )
                                            } else if (answer?.awardedPoints != null) {
                                                Text(
                                                    "Auto-marked: ${answer.awardedPoints} / ${question.points}",
                                                    color = TaskMuted,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }
                                    var scoreText by remember(item.submissionId, item.score, item.autoScore, item.manualPoints) {
                                        mutableStateOf(item.score?.toString() ?: if (item.manualPoints > 0.0) "" else item.autoScore.toString())
                                    }
                                    var feedbackText by remember(item.submissionId) { mutableStateOf("") }
                                    var returnToLearner by remember(item.submissionId) { mutableStateOf(false) }
                                    Spacer(Modifier.height(4.dp))
                                    Text("RECORD MARK", color = TaskMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                                    OutlinedTextField(
                                        value = scoreText,
                                        onValueChange = { scoreText = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Final score (maximum ${queue.task.maxScore})") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                    )
                                    OutlinedTextField(
                                        value = feedbackText,
                                        onValueChange = { feedbackText = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Feedback for the learner (optional)") },
                                        minLines = 2,
                                        maxLines = 4
                                    )
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = returnToLearner,
                                            onCheckedChange = { returnToLearner = it },
                                            enabled = state.gradingSubmissionId == null
                                        )
                                        Text("Return grade to learner now", color = TaskMuted, fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = {
                                            onGrade(item.submissionId, scoreText, feedbackText, returnToLearner, questionScores, questionFeedback)
                                        },
                                        enabled = state.gradingSubmissionId == null,
                                        colors = ButtonDefaults.buttonColors(containerColor = TaskInk),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (state.gradingSubmissionId == item.submissionId) {
                                            CircularProgressIndicator(color = Color.White, modifier = Modifier.height(16.dp))
                                        } else {
                                            Text(if (returnToLearner) "Save and return grade" else "Save grade")
                                        }
                                    }
                                    Text(
                                        "The school API validates teaching-load ownership, task limits and late penalties before recording this grade.",
                                        color = TaskMuted,
                                        fontSize = 10.sp,
                                        lineHeight = 15.sp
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
