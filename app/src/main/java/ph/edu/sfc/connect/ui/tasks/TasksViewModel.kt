package ph.edu.sfc.connect.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.data.remote.tasks.FacultyTasksDto
import ph.edu.sfc.connect.data.remote.tasks.StudentTasksDto
import ph.edu.sfc.connect.domain.repository.TasksRepository

data class TasksUiState(
    val isLoading: Boolean = false,
    val isConfigured: Boolean = false,
    val errorMessage: String? = null,
    val studentFeed: StudentTasksDto? = null,
    val facultyFeed: FacultyTasksDto? = null
)

class TasksViewModel(
    private val repository: TasksRepository?,
    private val role: String
) : ViewModel() {
    private val _uiState = MutableStateFlow(TasksUiState(isConfigured = repository != null))
    val uiState: StateFlow<TasksUiState> = _uiState.asStateFlow()

    fun refresh() {
        val repo = repository
        if (repo == null) {
            _uiState.value = _uiState.value.copy(
                isConfigured = false,
                errorMessage = "Task data is not connected. Check your internet connection and sign-in session."
            )
            return
        }
        if (role != "STUDENT" && role != "FACULTY") {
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
                        _uiState.value = TasksUiState(isConfigured = true, studentFeed = feed)
                    },
                    onFailure = { error ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to load your assignments."
                        )
                    }
                )
            } else {
                repo.loadFacultyTasks().fold(
                    onSuccess = { feed ->
                        _uiState.value = TasksUiState(isConfigured = true, facultyFeed = feed)
                    },
                    onFailure = { error ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to load your task centre."
                        )
                    }
                )
            }
        }
    }
}
