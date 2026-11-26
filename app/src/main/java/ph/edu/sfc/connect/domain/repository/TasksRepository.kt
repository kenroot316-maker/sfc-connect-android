package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.data.remote.tasks.FacultyTasksDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTasksDto

interface TasksRepository {
    suspend fun loadStudentTasks(): Result<StudentTasksDto>
    suspend fun loadFacultyTasks(): Result<FacultyTasksDto>
}
