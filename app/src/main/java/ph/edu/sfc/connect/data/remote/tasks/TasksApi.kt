package ph.edu.sfc.connect.data.remote.tasks

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/** Read-only list routes for learner and faculty task workspaces. */
interface TasksApi {
    @GET("v1/student/tasks")
    suspend fun studentTasks(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<StudentTasksDto>

    @GET("v1/tasks")
    suspend fun facultyTasks(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<FacultyTasksDto>

    @GET("v1/tasks/{id}/grading")
    suspend fun facultyTaskGradingQueue(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String
    ): Response<FacultyTaskGradingQueueDto>

    @POST("v1/tasks/{id}/submissions/{submissionId}/grade")
    suspend fun gradeFacultyTaskSubmission(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String,
        @Path("submissionId") submissionId: String,
        @Body body: GradeTaskSubmissionRequestDto
    ): Response<GradeTaskSubmissionResultDto>

    @GET("v1/tasks/{id}/board")
    suspend fun facultyTaskBoard(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String
    ): Response<FacultyTaskBoardDto>

    @GET("v1/tasks/loads")
    suspend fun facultyTaskLoads(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<List<FacultyTaskLoadDto>>

    @POST("v1/tasks")
    suspend fun createFacultyTask(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Body body: CreateFacultyTaskRequestDto
    ): Response<FacultyTaskActionResultDto>

    @POST("v1/tasks/{id}/publish")
    suspend fun publishFacultyTask(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String
    ): Response<FacultyTaskActionResultDto>

    @GET("v1/tasks/{id}")
    suspend fun facultyTaskDetail(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String
    ): Response<FacultyTaskAuthorDetailDto>

    @PATCH("v1/tasks/{id}")
    suspend fun updateFacultyTask(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String,
        @Body body: UpdateFacultyTaskRequestDto
    ): Response<FacultyTaskActionResultDto>

    @POST("v1/tasks/{id}/archive")
    suspend fun archiveFacultyTask(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String
    ): Response<FacultyTaskActionResultDto>

    @POST("v1/tasks/{id}/unarchive")
    suspend fun unarchiveFacultyTask(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String
    ): Response<FacultyTaskActionResultDto>

    @POST("v1/tasks/{id}/duplicate")
    suspend fun duplicateFacultyTask(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String
    ): Response<FacultyTaskActionResultDto>

    @GET("v1/student/tasks/{id}")
    suspend fun studentTaskDetail(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String
    ): Response<StudentTaskDetailDto>

    @POST("v1/student/tasks/{id}/start")
    suspend fun startStudentTask(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String
    ): Response<StudentTaskStartResultDto>

    @PATCH("v1/student/tasks/{id}/autosave")
    suspend fun autosaveStudentTask(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String,
        @Body body: StudentTaskWorkRequestDto
    ): Response<StudentTaskAutosaveResultDto>

    @POST("v1/student/tasks/{id}/submit")
    suspend fun submitStudentTask(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String,
        @Body body: StudentTaskWorkRequestDto
    ): Response<StudentTaskSubmitResultDto>

    @GET("v1/student/tasks/{id}/submission")
    suspend fun studentTaskSubmissionHistory(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("id") taskId: String
    ): Response<StudentTaskSubmissionHistoryDto>
}
