package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.data.remote.tasks.FacultyTasksDto
import ph.edu.sfc.connect.data.remote.tasks.FacultyTaskBoardDto
import ph.edu.sfc.connect.data.remote.tasks.FacultyTaskGradingQueueDto
import ph.edu.sfc.connect.data.remote.tasks.GradeTaskSubmissionRequestDto
import ph.edu.sfc.connect.data.remote.tasks.GradeTaskSubmissionResultDto
import ph.edu.sfc.connect.data.remote.tasks.FacultyTaskLoadDto
import ph.edu.sfc.connect.data.remote.tasks.CreateFacultyTaskRequestDto
import ph.edu.sfc.connect.data.remote.tasks.FacultyTaskActionResultDto
import ph.edu.sfc.connect.data.remote.tasks.FacultyTaskAuthorDetailDto
import ph.edu.sfc.connect.data.remote.tasks.UpdateFacultyTaskRequestDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTasksDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskDetailDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskStartResultDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskWorkRequestDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskAutosaveResultDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskSubmitResultDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskSubmissionHistoryDto

interface TasksRepository {
    suspend fun loadStudentTasks(): Result<StudentTasksDto>
    suspend fun loadFacultyTasks(): Result<FacultyTasksDto>
    suspend fun loadFacultyTaskBoard(taskId: String): Result<FacultyTaskBoardDto>
    suspend fun loadFacultyTaskGradingQueue(taskId: String): Result<FacultyTaskGradingQueueDto>
    suspend fun gradeFacultyTaskSubmission(
        taskId: String,
        submissionId: String,
        body: GradeTaskSubmissionRequestDto
    ): Result<GradeTaskSubmissionResultDto>
    suspend fun loadFacultyTaskLoads(): Result<List<FacultyTaskLoadDto>>
    suspend fun createFacultyTask(body: CreateFacultyTaskRequestDto): Result<FacultyTaskActionResultDto>
    suspend fun publishFacultyTask(taskId: String): Result<FacultyTaskActionResultDto>
    suspend fun loadFacultyTaskDetail(taskId: String): Result<FacultyTaskAuthorDetailDto>
    suspend fun updateFacultyTask(taskId: String, body: UpdateFacultyTaskRequestDto): Result<FacultyTaskActionResultDto>
    suspend fun archiveFacultyTask(taskId: String): Result<FacultyTaskActionResultDto>
    suspend fun unarchiveFacultyTask(taskId: String): Result<FacultyTaskActionResultDto>
    suspend fun duplicateFacultyTask(taskId: String): Result<FacultyTaskActionResultDto>
    suspend fun loadStudentTaskDetail(taskId: String): Result<StudentTaskDetailDto>
    suspend fun startStudentTask(taskId: String): Result<StudentTaskStartResultDto>
    suspend fun autosaveStudentTask(taskId: String, body: StudentTaskWorkRequestDto): Result<StudentTaskAutosaveResultDto>
    suspend fun submitStudentTask(taskId: String, body: StudentTaskWorkRequestDto): Result<StudentTaskSubmitResultDto>
    suspend fun loadStudentTaskSubmissionHistory(taskId: String): Result<StudentTaskSubmissionHistoryDto>
}
