package ph.edu.sfc.connect.data.remote.tasks

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header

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
}
