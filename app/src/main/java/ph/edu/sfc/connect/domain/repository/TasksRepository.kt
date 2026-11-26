package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.data.remote.tasks.FacultyTasksDto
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
    suspend fun loadStudentTaskDetail(taskId: String): Result<StudentTaskDetailDto>
    suspend fun startStudentTask(taskId: String): Result<StudentTaskStartResultDto>
    suspend fun autosaveStudentTask(taskId: String, body: StudentTaskWorkRequestDto): Result<StudentTaskAutosaveResultDto>
    suspend fun submitStudentTask(taskId: String, body: StudentTaskWorkRequestDto): Result<StudentTaskSubmitResultDto>
    suspend fun loadStudentTaskSubmissionHistory(taskId: String): Result<StudentTaskSubmissionHistoryDto>
}
