package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.tasks.*
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.repository.TasksRepository
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskDetailDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskStartResultDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskWorkRequestDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskAutosaveResultDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskSubmitResultDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTaskSubmissionHistoryDto
import retrofit2.Response

/** Uses the server's student-safe projection or caller-owned faculty task list. */
class TasksRepositoryImpl(
    private val api: TasksApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : TasksRepository {
    private val canManageOwnTeachingLoad = role in setOf(
        "FACULTY", "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN"
    )
    override suspend fun loadStudentTasks(): Result<StudentTasksDto> {
        if (role != "STUDENT") return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.studentTasks(token, campus).checked() }
    }
    override suspend fun loadFacultyTasks(): Result<FacultyTasksDto> {
        if (!canManageOwnTeachingLoad) return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.facultyTasks(token, campus).checked() }
    }

    override suspend fun loadFacultyTaskGradingQueue(taskId: String): Result<FacultyTaskGradingQueueDto> {
        if (!canManageOwnTeachingLoad) return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.facultyTaskGradingQueue(token, campus, taskId).checked() }
    }

    override suspend fun gradeFacultyTaskSubmission(
        taskId: String,
        submissionId: String,
        body: GradeTaskSubmissionRequestDto
    ): Result<GradeTaskSubmissionResultDto> {
        if (!canManageOwnTeachingLoad) return Result.failure(TasksFailure.Forbidden)
        return request { token, campus ->
            api.gradeFacultyTaskSubmission(token, campus, taskId, submissionId, body).checked()
        }
    }

    override suspend fun loadFacultyTaskBoard(taskId: String): Result<FacultyTaskBoardDto> {
        if (!canManageOwnTeachingLoad) return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.facultyTaskBoard(token, campus, taskId).checked() }
    }

    override suspend fun loadFacultyTaskLoads(): Result<List<FacultyTaskLoadDto>> {
        if (!canManageOwnTeachingLoad) return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.facultyTaskLoads(token, campus).checked() }
    }

    override suspend fun createFacultyTask(
        body: CreateFacultyTaskRequestDto
    ): Result<FacultyTaskActionResultDto> {
        if (!canManageOwnTeachingLoad) return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.createFacultyTask(token, campus, body).checked() }
    }

    override suspend fun publishFacultyTask(
        taskId: String
    ): Result<FacultyTaskActionResultDto> {
        if (!canManageOwnTeachingLoad) return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.publishFacultyTask(token, campus, taskId).checked() }
    }

    override suspend fun loadFacultyTaskDetail(taskId: String): Result<FacultyTaskAuthorDetailDto> {
        if (!canManageOwnTeachingLoad) return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.facultyTaskDetail(token, campus, taskId).checked() }
    }

    override suspend fun updateFacultyTask(
        taskId: String,
        body: UpdateFacultyTaskRequestDto
    ): Result<FacultyTaskActionResultDto> {
        if (!canManageOwnTeachingLoad) return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.updateFacultyTask(token, campus, taskId, body).checked() }
    }

    override suspend fun archiveFacultyTask(taskId: String): Result<FacultyTaskActionResultDto> {
        if (!canManageOwnTeachingLoad) return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.archiveFacultyTask(token, campus, taskId).checked() }
    }

    override suspend fun unarchiveFacultyTask(taskId: String): Result<FacultyTaskActionResultDto> {
        if (!canManageOwnTeachingLoad) return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.unarchiveFacultyTask(token, campus, taskId).checked() }
    }

    override suspend fun duplicateFacultyTask(taskId: String): Result<FacultyTaskActionResultDto> {
        if (!canManageOwnTeachingLoad) return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.duplicateFacultyTask(token, campus, taskId).checked() }
    }

    override suspend fun loadStudentTaskDetail(taskId: String): Result<StudentTaskDetailDto> {
        if (role != "STUDENT") return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.studentTaskDetail(token, campus, taskId).checked() }
    }

    override suspend fun startStudentTask(taskId: String): Result<StudentTaskStartResultDto> {
        if (role != "STUDENT") return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.startStudentTask(token, campus, taskId).checked() }
    }

    override suspend fun autosaveStudentTask(
        taskId: String,
        body: StudentTaskWorkRequestDto
    ): Result<StudentTaskAutosaveResultDto> {
        if (role != "STUDENT") return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.autosaveStudentTask(token, campus, taskId, body).checked() }
    }

    override suspend fun submitStudentTask(
        taskId: String,
        body: StudentTaskWorkRequestDto
    ): Result<StudentTaskSubmitResultDto> {
        if (role != "STUDENT") return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.submitStudentTask(token, campus, taskId, body).checked() }
    }

    override suspend fun loadStudentTaskSubmissionHistory(
        taskId: String
    ): Result<StudentTaskSubmissionHistoryDto> {
        if (role != "STUDENT") return Result.failure(TasksFailure.Forbidden)
        return request { token, campus -> api.studentTaskSubmissionHistory(token, campus, taskId).checked() }
    }
    private suspend fun <T> request(block: suspend (String, String) -> Result<T>): Result<T> {
        val campus = campusId?.takeIf(String::isNotBlank) ?: return Result.failure(TasksFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(TasksFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
        catch (_: IOException) { Result.failure(TasksFailure.NetworkUnavailable) }
        catch (e: TasksFailure) { Result.failure(e) }
        catch (_: Exception) { Result.failure(TasksFailure.Unexpected) }
    }
    private fun <T> Response<T>.checked(): Result<T> {
        if (!isSuccessful) return Result.failure(when (code()) {
            401 -> TasksFailure.SessionExpired
            403 -> TasksFailure.FeatureUnavailable
            404 -> TasksFailure.NoRecords
            429 -> TasksFailure.TooManyRequests
            in 500..599 -> TasksFailure.ServiceUnavailable
            else -> TasksFailure.RequestRejected
        })
        return body()?.let { Result.success(it) } ?: Result.failure(TasksFailure.InvalidResponse)
    }
}
sealed class TasksFailure(message: String) : Exception(message) {
    data object CampusContextRequired : TasksFailure("Your school account does not have a campus context for this service.")
    data object SessionUnavailable : TasksFailure("Your sign-in session is unavailable. Sign in again.")
    data object SessionExpired : TasksFailure("Your session has expired. Sign in again.")
    data object Forbidden : TasksFailure("This task workspace is not available for your account role.")
    data object FeatureUnavailable : TasksFailure("This service is not enabled for your campus or your account is not allowed to access it.")
    data object NoRecords : TasksFailure("No task records are available for this account.")
    data object TooManyRequests : TasksFailure("Please wait a moment before refreshing.")
    data object ServiceUnavailable : TasksFailure("The school task service is temporarily unavailable.")
    data object NetworkUnavailable : TasksFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : TasksFailure("The school service returned an invalid task response.")
    data object RequestRejected : TasksFailure("The task request could not be completed.")
    data object Unexpected : TasksFailure("Something went wrong while loading tasks.")
}
