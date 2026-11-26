package ph.edu.sfc.connect.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.data.remote.tasks.FacultyTasksDto
import ph.edu.sfc.connect.data.remote.tasks.FacultyTaskBoardDto
import ph.edu.sfc.connect.data.remote.tasks.FacultyTaskGradingQueueDto
import ph.edu.sfc.connect.data.remote.tasks.GradeTaskAnswerInputDto
import ph.edu.sfc.connect.data.remote.tasks.GradeTaskSubmissionRequestDto
import ph.edu.sfc.connect.data.remote.tasks.FacultyTaskLoadDto
import ph.edu.sfc.connect.data.remote.tasks.CreateFacultyTaskRequestDto
import ph.edu.sfc.connect.data.remote.tasks.FacultyTaskActionResultDto
import ph.edu.sfc.connect.data.remote.tasks.FacultyTaskAuthorDetailDto
import ph.edu.sfc.connect.data.remote.tasks.UpdateFacultyTaskRequestDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskAnswerInputDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskDetailDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskSubmissionHistoryDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskSubmitResultDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskWorkRequestDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTasksDto
import ph.edu.sfc.connect.domain.repository.TasksRepository
import ph.edu.sfc.connect.domain.repository.MediaRepository

data class TaskAnswerDraft(
    val selectedOptionIds: List<String> = emptyList(),
    val textAnswer: String? = null,
    val numericAnswer: Double? = null,
    val fileAssetIds: List<String> = emptyList()
)

data class TasksUiState(
    val isLoading: Boolean = false,
    val isConfigured: Boolean = false,
    val errorMessage: String? = null,
    val studentFeed: StudentTasksDto? = null,
    val facultyFeed: FacultyTasksDto? = null,
    val selectedFacultyBoardTaskId: String? = null,
    val facultyTaskBoard: FacultyTaskBoardDto? = null,
    val isFacultyBoardLoading: Boolean = false,
    val facultyBoardError: String? = null,
    val selectedGradingTaskId: String? = null,
    val facultyGradingQueue: FacultyTaskGradingQueueDto? = null,
    val isGradingQueueLoading: Boolean = false,
    val gradingQueueError: String? = null,
    val gradingSubmissionId: String? = null,
    val gradeActionMessage: String? = null,
    val gradeActionError: String? = null,
    val facultyLoads: List<FacultyTaskLoadDto> = emptyList(),
    val isLoadingFacultyLoads: Boolean = false,
    val isCreatingFacultyTask: Boolean = false,
    val publishingFacultyTaskId: String? = null,
    val editingFacultyTaskDetail: FacultyTaskAuthorDetailDto? = null,
    val isLoadingFacultyTaskDetail: Boolean = false,
    val isUpdatingFacultyTask: Boolean = false,
    val taskLifecycleActionId: String? = null,
    val facultyActionMessage: String? = null,
    val facultyActionError: String? = null,
    val selectedStudentTaskId: String? = null,
    val studentTaskDetail: StudentTaskDetailDto? = null,
    val submissionHistory: StudentTaskSubmissionHistoryDto? = null,
    val isDetailLoading: Boolean = false,
    val isHistoryLoading: Boolean = false,
    val isHistoryReady: Boolean = false,
    val isStartingTask: Boolean = false,
    val isAutosaving: Boolean = false,
    val isSubmittingTask: Boolean = false,
    val isUploadingAttachment: Boolean = false,
    val detailErrorMessage: String? = null,
    val taskStatusMessage: String? = null,
    val textResponse: String = "",
    val attachmentIds: List<String> = emptyList(),
    val answerDrafts: Map<String, TaskAnswerDraft> = emptyMap(),
    val editRevision: Long = 0
)

class TasksViewModel(
    private val repository: TasksRepository?,
    private val role: String,
    private val mediaRepository: MediaRepository? = null
) : ViewModel() {
    private val canManageOwnTeachingLoad = role in setOf(
        "FACULTY", "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN"
    )
    private val _uiState = MutableStateFlow(TasksUiState(isConfigured = repository != null))
    val uiState: StateFlow<TasksUiState> = _uiState.asStateFlow()
    private var autosaveJob: Job? = null

    fun refresh() {
        val repo = repository
        if (repo == null) {
            _uiState.value = _uiState.value.copy(
                isConfigured = false,
                errorMessage = "Task data is not connected. Check your internet connection and sign-in session."
            )
            return
        }
        if (role != "STUDENT" && !canManageOwnTeachingLoad) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Task lists are currently available for students and faculty accounts."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            if (role == "STUDENT") {
                repo.loadStudentTasks().fold(
                    onSuccess = { feed ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isConfigured = true,
                            errorMessage = null,
                            studentFeed = feed
                        )
                    },
                    onFailure = { error ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to load your assignments."
                        )
                    }
                )
            } else {
                val feedResult = repo.loadFacultyTasks()
                val loadsResult = repo.loadFacultyTaskLoads()
                val current = _uiState.value
                _uiState.value = current.copy(
                    isLoading = false,
                    isConfigured = feedResult.isSuccess,
                    facultyFeed = feedResult.getOrNull() ?: current.facultyFeed,
                    facultyLoads = loadsResult.getOrNull() ?: current.facultyLoads,
                    isLoadingFacultyLoads = false,
                    errorMessage = feedResult.exceptionOrNull()?.message,
                    facultyActionError = loadsResult.exceptionOrNull()?.message
                        ?: current.facultyActionError
                )
            }
        }
    }

    fun openFacultyTaskBoard(taskId: String) {
        if (!canManageOwnTeachingLoad) return
        _uiState.value = _uiState.value.copy(
            selectedFacultyBoardTaskId = taskId,
            facultyTaskBoard = null,
            isFacultyBoardLoading = true,
            facultyBoardError = null
        )
        val repo = repository ?: return
        viewModelScope.launch {
            repo.loadFacultyTaskBoard(taskId).fold(
                onSuccess = { board ->
                    _uiState.value = _uiState.value.copy(
                        facultyTaskBoard = board,
                        isFacultyBoardLoading = false,
                        facultyBoardError = null
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isFacultyBoardLoading = false,
                        facultyBoardError = error.message ?: "Unable to load the submission board."
                    )
                }
            )
        }
    }

    fun openFacultyGradingQueue(taskId: String) {
        if (!canManageOwnTeachingLoad) return
        _uiState.value = _uiState.value.copy(
            selectedGradingTaskId = taskId,
            facultyGradingQueue = null,
            isGradingQueueLoading = true,
            gradingQueueError = null
        )
        val repo = repository ?: return
        viewModelScope.launch {
            repo.loadFacultyTaskGradingQueue(taskId).fold(
                onSuccess = { queue ->
                    _uiState.value = _uiState.value.copy(
                        facultyGradingQueue = queue,
                        isGradingQueueLoading = false,
                        gradingQueueError = null
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isGradingQueueLoading = false,
                        gradingQueueError = error.message ?: "Unable to load the grading queue."
                    )
                }
            )
        }
    }

    fun closeFacultyGradingQueue() {
        _uiState.value = _uiState.value.copy(
            selectedGradingTaskId = null,
            facultyGradingQueue = null,
            isGradingQueueLoading = false,
            gradingQueueError = null
        )
    }

    fun refreshFacultyGradingQueue() {
        _uiState.value.selectedGradingTaskId?.let(::openFacultyGradingQueue)
    }

    fun gradeFacultySubmission(
        taskId: String,
        submissionId: String,
        scoreText: String,
        feedback: String,
        returnToLearner: Boolean,
        questionScores: Map<String, String> = emptyMap(),
        questionFeedback: Map<String, String> = emptyMap()
    ) {
        val repo = repository ?: return
        val current = _uiState.value
        if (!canManageOwnTeachingLoad || current.gradingSubmissionId != null) return
        val queue = current.facultyGradingQueue ?: return
        val item = queue.items.firstOrNull { it.submissionId == submissionId } ?: return

        val questionById = queue.questions.associateBy { it.id }
        val answerGrades = mutableListOf<GradeTaskAnswerInputDto>()
        for ((questionId, rawPoints) in questionScores) {
            if (rawPoints.isBlank()) continue
            val question = questionById[questionId]
            if (question == null) {
                _uiState.value = current.copy(
                    gradeActionError = "A question in this grading form is no longer available.",
                    gradeActionMessage = null
                )
                return
            }
            val existingAnswer = item.answers.firstOrNull { it.questionId == questionId }
            val manuallyGradable = existingAnswer != null && (
                question.type.equals("LONG_TEXT", ignoreCase = true) ||
                question.type.equals("FILE_UPLOAD", ignoreCase = true) ||
                existingAnswer.awardedPoints == null
            )
            // Never rewrite automatic marks as manual overrides just because
            // they are present in the queue response.
            if (!manuallyGradable) continue

            val points = rawPoints.trim().toDoubleOrNull()
            if (points == null || !points.isFinite() || points < 0.0 || points > question.points) {
                _uiState.value = current.copy(
                    gradeActionError = "Enter a valid mark from 0 to ${question.points} for each question.",
                    gradeActionMessage = null
                )
                return
            }
            val perQuestionFeedback = questionFeedback[questionId]?.trim()
            if (perQuestionFeedback != null && perQuestionFeedback.length > 2000) {
                _uiState.value = current.copy(
                    gradeActionError = "Per-question feedback must be 2,000 characters or fewer.",
                    gradeActionMessage = null
                )
                return
            }
            answerGrades += GradeTaskAnswerInputDto(
                questionId = questionId,
                awardedPoints = points,
                feedback = perQuestionFeedback?.takeIf(String::isNotEmpty)
            )
        }

        // Require marks for all manually graded answers and keep the total consistent.
        if (queue.questions.isNotEmpty()) {
            var rubricTotal = 0.0
            for (question in queue.questions) {
                val answer = item.answers.firstOrNull { it.questionId == question.id } ?: continue
                val isManual = question.type.equals("LONG_TEXT", ignoreCase = true) ||
                    question.type.equals("FILE_UPLOAD", ignoreCase = true) || answer.awardedPoints == null
                val points = if (isManual) {
                    val raw = questionScores[question.id]?.trim().orEmpty()
                    if (raw.isBlank()) {
                        _uiState.value = current.copy(gradeActionError = "Enter a mark for every answered question that requires manual grading.", gradeActionMessage = null)
                        return
                    }
                    raw.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 && it <= question.points } ?: run {
                        _uiState.value = current.copy(gradeActionError = "Enter a valid mark from 0 to " + question.points + " for each question.", gradeActionMessage = null)
                        return
                    }
                } else answer.awardedPoints ?: 0.0
                rubricTotal += points
            }
            rubricTotal = kotlin.math.round(rubricTotal * 100.0) / 100.0
            val enteredTotal = scoreText.trim().toDoubleOrNull()
            if (enteredTotal == null || !enteredTotal.isFinite() || kotlin.math.abs(enteredTotal - rubricTotal) > 0.01) {
                _uiState.value = current.copy(gradeActionError = "Final score must equal the sum of question marks (" + rubricTotal + ").", gradeActionMessage = null)
                return
            }
        }

        val score = scoreText.trim().toDoubleOrNull()
        if (score == null || !score.isFinite() || score < 0.0 || score > queue.task.maxScore) {
            _uiState.value = current.copy(
                gradeActionError = "Enter a valid total score from 0 to " + queue.task.maxScore + ".",
                gradeActionMessage = null
            )
            return
        }
        if (feedback.length > 4000) {
            _uiState.value = current.copy(
                gradeActionError = "Overall feedback must be 4,000 characters or fewer.",
                gradeActionMessage = null
            )
            return
        }

        _uiState.value = current.copy(
            gradingSubmissionId = submissionId,
            gradeActionError = null,
            gradeActionMessage = null
        )
        viewModelScope.launch {
            repo.gradeFacultyTaskSubmission(
                taskId,
                submissionId,
                GradeTaskSubmissionRequestDto(
                    score = score,
                    feedback = feedback.trim().takeIf(String::isNotEmpty),
                    returnToLearner = returnToLearner,
                    answers = answerGrades
                )
            ).fold(
                onSuccess = {
                    repo.loadFacultyTaskGradingQueue(taskId).fold(
                        onSuccess = { refreshed ->
                            _uiState.value = _uiState.value.copy(
                                facultyGradingQueue = refreshed,
                                gradingSubmissionId = null,
                                gradeActionError = null,
                                gradeActionMessage = if (returnToLearner) {
                                    "Question marks and overall grade saved and returned to the learner."
                                } else {
                                    "Question marks and overall grade saved internally. They have not been returned to the learner."
                                }
                            )
                        },
                        onFailure = {
                            _uiState.value = _uiState.value.copy(
                                gradingSubmissionId = null,
                                gradeActionError = null,
                                gradeActionMessage = "Grade saved. Refresh the queue to confirm the latest status."
                            )
                        }
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        gradingSubmissionId = null,
                        gradeActionMessage = null,
                        gradeActionError = error.message
                            ?: "The school service rejected the grading request."
                    )
                }
            )
        }
    }

    fun closeFacultyTaskBoard() {
        _uiState.value = _uiState.value.copy(
            selectedFacultyBoardTaskId = null,
            facultyTaskBoard = null,
            isFacultyBoardLoading = false,
            facultyBoardError = null
        )
    }

    fun refreshFacultyTaskBoard() {
        _uiState.value.selectedFacultyBoardTaskId?.let(::openFacultyTaskBoard)
    }

    fun createFacultyTask(
        loadId: String,
        kind: String,
        title: String,
        instructions: String,
        component: String,
        submissionMode: String,
        maxScoreText: String
    ) {
        val repo = repository ?: return
        if (!canManageOwnTeachingLoad || _uiState.value.isCreatingFacultyTask) return
        val current = _uiState.value
        val load = current.facultyLoads.firstOrNull { it.id == loadId }
        if (load == null) {
            _uiState.value = current.copy(facultyActionError = "Choose one of your assigned teaching loads.")
            return
        }
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || cleanTitle.length > 200) {
            _uiState.value = current.copy(facultyActionError = "Enter a task title between 1 and 200 characters.")
            return
        }
        if (kind !in setOf("ASSIGNMENT", "ACTIVITY", "PROJECT")) {
            _uiState.value = current.copy(facultyActionError = "Quiz authoring will be enabled after the question builder is implemented.")
            return
        }
        if (submissionMode !in setOf("TEXT", "FILE", "PAPER", "NONE")) {
            _uiState.value = current.copy(facultyActionError = "Choose a supported non-quiz submission mode.")
            return
        }
        val allowedComponents = if (load.isBasicEd) setOf("WW", "PT", "QA") else setOf("FINAL")
        if (component !in allowedComponents) {
            _uiState.value = current.copy(
                facultyActionError = if (load.isBasicEd) {
                    "Basic Education tasks must feed WW, PT or QA."
                } else {
                    "College tasks must feed the FINAL component."
                }
            )
            return
        }
        val maxScore = maxScoreText.toDoubleOrNull()
        if (maxScore == null || !maxScore.isFinite() || maxScore <= 0.0 || maxScore > 10000.0) {
            _uiState.value = current.copy(facultyActionError = "Enter a maximum score greater than 0 and no more than 10,000.")
            return
        }
        val request = CreateFacultyTaskRequestDto(
            loadId = loadId,
            kind = kind,
            title = cleanTitle,
            instructions = instructions.trim().takeIf { it.isNotBlank() },
            component = component,
            submissionMode = submissionMode,
            maxScore = maxScore
        )
        _uiState.value = current.copy(
            isCreatingFacultyTask = true,
            facultyActionError = null,
            facultyActionMessage = null
        )
        viewModelScope.launch {
            repo.createFacultyTask(request).fold(
                onSuccess = { result ->
                    _uiState.value = _uiState.value.copy(
                        isCreatingFacultyTask = false,
                        facultyActionMessage = "Draft created. Review it in your task centre before publishing.",
                        facultyActionError = null
                    )
                    refresh()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isCreatingFacultyTask = false,
                        facultyActionError = error.message ?: "Unable to create the task draft."
                    )
                }
            )
        }
    }

    fun openFacultyTaskEdit(taskId: String) {
        val repo = repository ?: return
        if (!canManageOwnTeachingLoad || _uiState.value.isLoadingFacultyTaskDetail) return
        _uiState.value = _uiState.value.copy(
            editingFacultyTaskDetail = null,
            isLoadingFacultyTaskDetail = true,
            facultyActionError = null,
            facultyActionMessage = null
        )
        viewModelScope.launch {
            repo.loadFacultyTaskDetail(taskId).fold(
                onSuccess = { detail ->
                    _uiState.value = _uiState.value.copy(
                        isLoadingFacultyTaskDetail = false,
                        editingFacultyTaskDetail = detail.takeIf { it.canAuthor },
                        facultyActionError = if (detail.canAuthor) null else {
                            "Only the faculty member assigned to this teaching load can edit this task."
                        }
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoadingFacultyTaskDetail = false,
                        facultyActionError = error.message ?: "Unable to load task details for editing."
                    )
                }
            )
        }
    }

    fun closeFacultyTaskEdit() {
        if (_uiState.value.isUpdatingFacultyTask) return
        _uiState.value = _uiState.value.copy(editingFacultyTaskDetail = null)
    }

    fun updateFacultyTask(
        title: String,
        instructions: String,
        component: String,
        submissionMode: String,
        maxScoreText: String
    ) {
        val repo = repository ?: return
        val current = _uiState.value
        val detail = current.editingFacultyTaskDetail ?: return
        if (!canManageOwnTeachingLoad || !detail.canAuthor || current.isUpdatingFacultyTask) return

        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || cleanTitle.length > 200) {
            _uiState.value = current.copy(facultyActionError = "Enter a task title between 1 and 200 characters.")
            return
        }
        if (instructions.length > 8000) {
            _uiState.value = current.copy(facultyActionError = "Instructions must be 8,000 characters or fewer.")
            return
        }
        if (component !in setOf("WW", "PT", "QA", "FINAL")) {
            _uiState.value = current.copy(facultyActionError = "Choose a valid grading component.")
            return
        }
        if (submissionMode !in setOf("TEXT", "FILE", "PAPER", "NONE", "ONLINE")) {
            _uiState.value = current.copy(facultyActionError = "Choose a valid submission method.")
            return
        }
        val maxScore = if (detail.task.kind.equals("QUIZ", ignoreCase = true)) {
            null // Quiz score is derived from its questions by the server.
        } else {
            maxScoreText.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 && it <= 10000.0 }
                ?: run {
                    _uiState.value = current.copy(
                        facultyActionError = "Enter a maximum score greater than 0 and no more than 10,000."
                    )
                    return
                }
        }

        _uiState.value = current.copy(
            isUpdatingFacultyTask = true,
            facultyActionError = null,
            facultyActionMessage = null
        )
        viewModelScope.launch {
            repo.updateFacultyTask(
                detail.task.id,
                UpdateFacultyTaskRequestDto(
                    title = cleanTitle,
                    instructions = instructions.trim(),
                    component = component,
                    submissionMode = submissionMode,
                    maxScore = maxScore
                )
            ).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isUpdatingFacultyTask = false,
                        editingFacultyTaskDetail = null,
                        facultyActionError = null,
                        facultyActionMessage = "Task details updated."
                    )
                    refresh()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isUpdatingFacultyTask = false,
                        facultyActionError = error.message ?: "Unable to update this task."
                    )
                }
            )
        }
    }

    fun archiveFacultyTask(taskId: String) {
        performFacultyTaskLifecycle(taskId, "Task archived and kept in the school record.") { repo, id ->
            repo.archiveFacultyTask(id)
        }
    }

    fun unarchiveFacultyTask(taskId: String) {
        performFacultyTaskLifecycle(taskId, "Task restored as a draft.") { repo, id ->
            repo.unarchiveFacultyTask(id)
        }
    }

    fun duplicateFacultyTask(taskId: String) {
        performFacultyTaskLifecycle(taskId, "A new draft copy was created.") { repo, id ->
            repo.duplicateFacultyTask(id)
        }
    }

    private fun performFacultyTaskLifecycle(
        taskId: String,
        successMessage: String,
        action: suspend (TasksRepository, String) -> Result<FacultyTaskActionResultDto>
    ) {
        val repo = repository ?: return
        val current = _uiState.value
        if (!canManageOwnTeachingLoad || current.taskLifecycleActionId != null || current.isUpdatingFacultyTask) return
        _uiState.value = current.copy(
            taskLifecycleActionId = taskId,
            facultyActionError = null,
            facultyActionMessage = null
        )
        viewModelScope.launch {
            action(repo, taskId).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        taskLifecycleActionId = null,
                        facultyActionError = null,
                        facultyActionMessage = successMessage
                    )
                    refresh()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        taskLifecycleActionId = null,
                        facultyActionError = error.message ?: "The school service rejected this task action."
                    )
                }
            )
        }
    }

    fun publishFacultyTask(taskId: String) {
        val repo = repository ?: return
        val current = _uiState.value
        val task = current.facultyFeed?.tasks?.firstOrNull { it.id == taskId } ?: return
        if (!canManageOwnTeachingLoad || current.publishingFacultyTaskId != null) return
        if (!task.status.equals("DRAFT", ignoreCase = true)) return
        if (task.kind.equals("QUIZ", ignoreCase = true) || task.submissionMode.equals("ONLINE", ignoreCase = true)) {
            _uiState.value = current.copy(
                facultyActionError = "Add and review quiz questions before publishing. The native question builder is not available yet."
            )
            return
        }
        _uiState.value = current.copy(
            publishingFacultyTaskId = taskId,
            facultyActionError = null,
            facultyActionMessage = null
        )
        viewModelScope.launch {
            repo.publishFacultyTask(taskId).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        publishingFacultyTaskId = null,
                        facultyActionMessage = "Task published. It is now available to eligible learners.",
                        facultyActionError = null
                    )
                    refresh()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        publishingFacultyTaskId = null,
                        facultyActionError = error.message ?: "Unable to publish this task."
                    )
                }
            )
        }
    }

    fun clearFacultyActionMessages() {
        _uiState.value = _uiState.value.copy(
            facultyActionMessage = null,
            facultyActionError = null
        )
    }

    fun openStudentTask(taskId: String) {
        openStudentTask(taskId, preserveStatusMessage = false)
    }

    private fun openStudentTask(taskId: String, preserveStatusMessage: Boolean) {
        if (role != "STUDENT") return
        val repo = repository ?: run {
            _uiState.value = _uiState.value.copy(
                detailErrorMessage = "Task data is not connected. Sign in and reconnect to the school service."
            )
            return
        }
        autosaveJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedStudentTaskId = taskId,
            studentTaskDetail = null,
            submissionHistory = null,
            isDetailLoading = true,
            isHistoryLoading = false,
            isHistoryReady = false,
            isStartingTask = false,
            isAutosaving = false,
            isSubmittingTask = false,
            isUploadingAttachment = false,
            detailErrorMessage = null,
            taskStatusMessage = if (preserveStatusMessage) _uiState.value.taskStatusMessage else null,
            textResponse = "",
            attachmentIds = emptyList(),
            answerDrafts = emptyMap()
        )
        viewModelScope.launch {
            repo.loadStudentTaskDetail(taskId).fold(
                onSuccess = { detail ->
                    _uiState.value = _uiState.value.copy(
                        studentTaskDetail = detail,
                        isDetailLoading = false,
                        isHistoryLoading = true,
                        isHistoryReady = false,
                        detailErrorMessage = null,
                        textResponse = detail.submission?.textResponse.orEmpty(),
                        attachmentIds = detail.submission?.attachmentIds.orEmpty()
                    )
                    loadStudentTaskSubmissionHistory(taskId)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isDetailLoading = false,
                        detailErrorMessage = error.message ?: "Unable to open this task."
                    )
                }
            )
        }
    }

    fun closeStudentTask() {
        val current = _uiState.value
        val taskId = current.selectedStudentTaskId ?: return
        autosaveJob?.cancel()

        val hasOpenAttempt = current.studentTaskDetail?.submission?.status
            ?.equals("IN_PROGRESS", ignoreCase = true) == true
        if (!hasOpenAttempt) {
            clearSelectedStudentTask()
            return
        }
        if (current.isAutosaving || current.isSubmittingTask || current.isUploadingAttachment) {
            _uiState.value = current.copy(
                detailErrorMessage = "Your current save or submission is still processing. Wait for it to finish before leaving this task."
            )
            return
        }

        val repo = repository ?: run {
            _uiState.value = current.copy(
                detailErrorMessage = "Unable to save this task because the school service is disconnected. Keep this screen open and try again."
            )
            return
        }
        _uiState.value = current.copy(isAutosaving = true, detailErrorMessage = null)
        viewModelScope.launch {
            repo.autosaveStudentTask(taskId, workRequest(current)).fold(
                onSuccess = {
                    if (_uiState.value.selectedStudentTaskId == taskId) {
                        clearSelectedStudentTask()
                    }
                },
                onFailure = { error ->
                    if (_uiState.value.selectedStudentTaskId == taskId) {
                        _uiState.value = _uiState.value.copy(
                            isAutosaving = false,
                            detailErrorMessage = error.message
                                ?: "Unable to save your latest changes. Keep this screen open and try again."
                        )
                    }
                }
            )
        }
    }

    private fun clearSelectedStudentTask() {
        _uiState.value = _uiState.value.copy(
            selectedStudentTaskId = null,
            studentTaskDetail = null,
            submissionHistory = null,
            isDetailLoading = false,
            isHistoryLoading = false,
            isHistoryReady = false,
            isStartingTask = false,
            isAutosaving = false,
            isSubmittingTask = false,
            isUploadingAttachment = false,
            detailErrorMessage = null,
            taskStatusMessage = null,
            textResponse = "",
            attachmentIds = emptyList(),
            answerDrafts = emptyMap()
        )
    }

    fun startStudentTask() {
        val repo = repository ?: return
        val taskId = _uiState.value.selectedStudentTaskId ?: return
        if (role != "STUDENT" || _uiState.value.isStartingTask || _uiState.value.isUploadingAttachment) return
        val detail = _uiState.value.studentTaskDetail ?: return
        val mode = detail.task.submissionMode.orEmpty()
        if (mode.equals("PAPER", ignoreCase = true) || mode.equals("NONE", ignoreCase = true)) {
            _uiState.value = _uiState.value.copy(
                detailErrorMessage = if (mode.equals("PAPER", ignoreCase = true)) {
                    "This task is submitted on paper. Follow your teacher's paper instructions."
                } else {
                    "This task does not require a digital submission."
                }
            )
            return
        }
        _uiState.value = _uiState.value.copy(isStartingTask = true, detailErrorMessage = null)
        viewModelScope.launch {
            repo.startStudentTask(taskId).fold(
                onSuccess = { result ->
                    _uiState.value = _uiState.value.copy(
                        isStartingTask = false,
                        taskStatusMessage = if (result.resumed) {
                            "Your saved attempt has been reopened."
                        } else {
                            "Your attempt has started. The server controls the deadline."
                        }
                    )
                    openStudentTask(taskId, preserveStatusMessage = true)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isStartingTask = false,
                        detailErrorMessage = error.message ?: "Unable to start this task."
                    )
                }
            )
        }
    }

    fun updateTextResponse(value: String) {
        _uiState.value = _uiState.value.copy(
            textResponse = value,
            taskStatusMessage = null,
            editRevision = _uiState.value.editRevision + 1
        )
        scheduleAutosave()
    }

    fun updateAnswer(questionId: String, draft: TaskAnswerDraft) {
        val current = _uiState.value
        _uiState.value = current.copy(
            answerDrafts = current.answerDrafts + (questionId to draft),
            taskStatusMessage = null,
            editRevision = current.editRevision + 1
        )
        scheduleAutosave()
    }

    fun setTaskAttachmentError(message: String) {
        _uiState.value = _uiState.value.copy(detailErrorMessage = message)
    }

    fun uploadStudentTaskImage(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        targetQuestionId: String? = null
    ) {
        val current = _uiState.value
        val taskId = current.selectedStudentTaskId
        val detail = current.studentTaskDetail
        val uploader = mediaRepository
        if (role != "STUDENT" || taskId == null || detail == null) return
        if (current.isUploadingAttachment || current.isAutosaving || current.isSubmittingTask) return
        if (detail.submission?.status?.uppercase() != "IN_PROGRESS") {
            setTaskAttachmentError("Start this task before attaching an image.")
            return
        }
        if (targetQuestionId == null &&
            !detail.task.submissionMode.equals("FILE", ignoreCase = true)
        ) {
            setTaskAttachmentError("This task does not accept task-level file attachments.")
            return
        }
        if (targetQuestionId != null) {
            val question = detail.questions.firstOrNull { it.id == targetQuestionId }
            if (question?.type?.equals("FILE_UPLOAD", ignoreCase = true) != true) {
                setTaskAttachmentError("This question does not accept image attachments.")
                return
            }
        }
        if (targetQuestionId == null && current.attachmentIds.size >= 20) {
            setTaskAttachmentError("A task submission can contain up to 20 images.")
            return
        }
        if (targetQuestionId != null &&
            (current.answerDrafts[targetQuestionId]?.fileAssetIds?.size ?: 0) >= 10
        ) {
            setTaskAttachmentError("A file question can contain up to 10 images.")
            return
        }
        if (uploader == null) {
            setTaskAttachmentError("Secure image upload is not connected in this build.")
            return
        }

        _uiState.value = current.copy(
            isUploadingAttachment = true,
            detailErrorMessage = null,
            taskStatusMessage = null
        )
        viewModelScope.launch {
            uploader.uploadTaskSubmissionImage(fileName, mimeType, bytes).fold(
                onSuccess = { asset ->
                    val latest = _uiState.value
                    if (latest.selectedStudentTaskId == taskId) {
                        val updated = if (targetQuestionId == null) {
                            latest.copy(attachmentIds = latest.attachmentIds + asset.id)
                        } else {
                            val draft = latest.answerDrafts[targetQuestionId] ?: TaskAnswerDraft()
                            latest.copy(
                                answerDrafts = latest.answerDrafts + (
                                    targetQuestionId to draft.copy(fileAssetIds = draft.fileAssetIds + asset.id)
                                )
                            )
                        }
                        _uiState.value = updated.copy(
                            isUploadingAttachment = false,
                            taskStatusMessage = "Image uploaded. Your task progress will be saved automatically.",
                            editRevision = updated.editRevision + 1
                        )
                        scheduleAutosave()
                    }
                },
                onFailure = { error ->
                    if (_uiState.value.selectedStudentTaskId == taskId) {
                        _uiState.value = _uiState.value.copy(
                            isUploadingAttachment = false,
                            detailErrorMessage = error.message ?: "Unable to upload this image."
                        )
                    }
                }
            )
        }
    }

    fun removeStudentTaskImage(targetQuestionId: String?, assetId: String) {
        val current = _uiState.value
        if (current.isAutosaving || current.isSubmittingTask || current.isUploadingAttachment) return
        val updated = if (targetQuestionId == null) {
            current.copy(attachmentIds = current.attachmentIds - assetId)
        } else {
            val draft = current.answerDrafts[targetQuestionId] ?: return
            current.copy(
                answerDrafts = current.answerDrafts + (
                    targetQuestionId to draft.copy(fileAssetIds = draft.fileAssetIds - assetId)
                )
            )
        }
        _uiState.value = updated.copy(
            editRevision = updated.editRevision + 1,
            taskStatusMessage = "Image removed. Your task progress will be saved."
        )
        scheduleAutosave()
    }

    fun saveStudentTaskProgress() {
        autosaveJob?.cancel()
        val taskId = _uiState.value.selectedStudentTaskId ?: return
        viewModelScope.launch { saveProgress(taskId, showSavedMessage = true) }
    }

    private fun scheduleAutosave() {
        val current = _uiState.value
        val taskId = current.selectedStudentTaskId ?: return
        if (current.studentTaskDetail?.submission?.status?.uppercase() != "IN_PROGRESS") return
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(AUTOSAVE_DEBOUNCE_MILLIS)
            saveProgress(taskId, showSavedMessage = false)
        }
    }

    private suspend fun saveProgress(taskId: String, showSavedMessage: Boolean) {
        val repo = repository ?: return
        val current = _uiState.value
        if (current.selectedStudentTaskId != taskId ||
            current.studentTaskDetail?.submission?.status?.uppercase() != "IN_PROGRESS" ||
            current.isAutosaving || current.isSubmittingTask || current.isUploadingAttachment
        ) return

        _uiState.value = current.copy(isAutosaving = true, detailErrorMessage = null)
        repo.autosaveStudentTask(taskId, workRequest(current)).fold(
            onSuccess = {
                val latest = _uiState.value
                if (latest.selectedStudentTaskId == taskId) {
                    val editedDuringSave = latest.editRevision != current.editRevision
                    _uiState.value = latest.copy(
                        isAutosaving = false,
                        taskStatusMessage = if (showSavedMessage && !editedDuringSave) {
                            "Your progress was saved."
                        } else {
                            "Saved"
                        }
                    )
                    // A learner may keep typing while the request is in flight.
                    // Persist that newer revision after this request completes.
                    if (editedDuringSave) scheduleAutosave()
                }
            },
            onFailure = { error ->
                val latest = _uiState.value
                if (latest.selectedStudentTaskId == taskId) {
                    _uiState.value = latest.copy(
                        isAutosaving = false,
                        detailErrorMessage = error.message ?: "Unable to save your progress."
                    )
                }
            }
        )
    }

    fun submitStudentTask() {
        val repo = repository ?: return
        val current = _uiState.value
        val taskId = current.selectedStudentTaskId ?: return
        val detail = current.studentTaskDetail ?: return
        if (role != "STUDENT" || current.isSubmittingTask || current.isAutosaving || current.isUploadingAttachment) return
        if (!current.isHistoryReady) {
            _uiState.value = current.copy(
                detailErrorMessage = "Wait until your saved answers have been restored before submitting."
            )
            return
        }
        if (detail.submission?.status?.uppercase() != "IN_PROGRESS") {
            _uiState.value = current.copy(detailErrorMessage = "Start this task before submitting your work.")
            return
        }
        if (current.isUploadingAttachment) {
            _uiState.value = current.copy(detailErrorMessage = "Wait for the image upload to finish before submitting.")
            return
        }
        if (detail.task.submissionMode.equals("FILE", ignoreCase = true) && current.attachmentIds.isEmpty()) {
            _uiState.value = current.copy(
                detailErrorMessage = "Attach at least one JPEG, PNG or WebP image before submitting this file task."
            )
            return
        }
        val missingRequiredImage = detail.questions.firstOrNull { question ->
            question.type.equals("FILE_UPLOAD", ignoreCase = true) &&
                question.required &&
                current.answerDrafts[question.id]?.fileAssetIds.isNullOrEmpty()
        }
        if (missingRequiredImage != null) {
            _uiState.value = current.copy(
                detailErrorMessage = "Attach an image to required file question ${missingRequiredImage.order} before submitting."
            )
            return
        }

        autosaveJob?.cancel()
        _uiState.value = current.copy(isSubmittingTask = true, detailErrorMessage = null)
        viewModelScope.launch {
            repo.submitStudentTask(taskId, workRequest(_uiState.value)).fold(
                onSuccess = { result ->
                    val message = result.note ?: when {
                        result.pendingManualGrading -> "Your work was submitted for teacher review."
                        else -> "Your work was submitted."
                    }
                    val latest = _uiState.value
                    _uiState.value = latest.copy(
                        isSubmittingTask = false,
                        taskStatusMessage = message,
                        studentTaskDetail = latest.studentTaskDetail?.copy(submission = null),
                        isHistoryLoading = true,
                        isHistoryReady = false
                    )
                    loadStudentTaskSubmissionHistory(taskId)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isSubmittingTask = false,
                        detailErrorMessage = error.message ?: "Unable to submit this task."
                    )
                }
            )
        }
    }

    private fun workRequest(state: TasksUiState): StudentTaskWorkRequestDto =
        StudentTaskWorkRequestDto(
            answers = state.answerDrafts.map { (questionId, answer) ->
                StudentTaskAnswerInputDto(
                    questionId = questionId,
                    selectedOptionIds = answer.selectedOptionIds,
                    textAnswer = answer.textAnswer,
                    numericAnswer = answer.numericAnswer,
                    fileAssetIds = answer.fileAssetIds
                )
            },
            textResponse = state.textResponse,
            attachmentIds = state.attachmentIds
        )

    fun retryStudentTaskSubmissionHistory() {
        val taskId = _uiState.value.selectedStudentTaskId ?: return
        _uiState.value = _uiState.value.copy(
            isHistoryLoading = true,
            isHistoryReady = false,
            detailErrorMessage = null
        )
        viewModelScope.launch { loadStudentTaskSubmissionHistory(taskId) }
    }

    private suspend fun loadStudentTaskSubmissionHistory(taskId: String) {
        val repo = repository ?: return
        repo.loadStudentTaskSubmissionHistory(taskId).fold(
            onSuccess = { history ->
                val activeAttempt = history.attempts.firstOrNull {
                    it.status.equals("IN_PROGRESS", ignoreCase = true)
                }
                val drafts = activeAttempt?.answers?.associate { answer ->
                    answer.questionId to TaskAnswerDraft(
                        selectedOptionIds = answer.selectedOptionIds,
                        textAnswer = answer.textAnswer,
                        numericAnswer = answer.numericAnswer,
                        fileAssetIds = answer.fileAssetIds
                    )
                }.orEmpty()
                val current = _uiState.value
                if (current.selectedStudentTaskId == taskId) {
                    _uiState.value = current.copy(
                        submissionHistory = history,
                        isHistoryLoading = false,
                        isHistoryReady = true,
                        detailErrorMessage = null,
                        answerDrafts = if (activeAttempt != null) drafts else current.answerDrafts,
                        textResponse = activeAttempt?.textResponse ?: current.textResponse,
                        attachmentIds = activeAttempt?.attachmentIds ?: current.attachmentIds
                    )
                }
            },
            onFailure = { error ->
                val current = _uiState.value
                if (current.selectedStudentTaskId == taskId) {
                    _uiState.value = current.copy(
                        isHistoryLoading = false,
                        isHistoryReady = false,
                        detailErrorMessage = error.message
                            ?: "Unable to restore your saved answers. Retry before continuing."
                    )
                }
            }
        )
    }

    companion object {
        private const val AUTOSAVE_DEBOUNCE_MILLIS = 900L
    }
}
