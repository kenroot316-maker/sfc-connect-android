package ph.edu.sfc.connect.ui.faculty

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.data.security.EncryptedOfflineStore
import ph.edu.sfc.connect.domain.model.AcademicLoad
import ph.edu.sfc.connect.domain.repository.AcademicDataRepository

data class FacultyWorkspaceState(
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val assignedLoads: List<AcademicLoad> = emptyList(),
    val isCached: Boolean = false,
    val lastSyncedAtMillis: Long? = null
)

private data class FacultyCacheSnapshot(
    val assignedLoads: List<AcademicLoad>
)

class FacultyWorkspaceViewModel(
    private val repository: AcademicDataRepository? = null,
    private val role: String,
    private val offlineStore: EncryptedOfflineStore? = null,
    private val cacheNamespace: String? = null
) : ViewModel() {
    private val gson = Gson()
    private val isFaculty = role == "FACULTY"
    private val _uiState = MutableStateFlow(
        FacultyWorkspaceState(isConfigured = repository != null && isFaculty)
    )
    val uiState: StateFlow<FacultyWorkspaceState> = _uiState.asStateFlow()

    init {
        restoreCachedSnapshot()
    }

    private fun restoreCachedSnapshot() {
        val namespace = cacheNamespace ?: return
        val saved = runCatching { offlineStore?.read(namespace, CACHE_MAX_AGE_MILLIS) }.getOrNull() ?: return
        val snapshot = runCatching { gson.fromJson(saved.json, FacultyCacheSnapshot::class.java) }.getOrNull() ?: return
        _uiState.value = _uiState.value.copy(
            assignedLoads = snapshot.assignedLoads.orEmpty(),
            isCached = true,
            lastSyncedAtMillis = saved.savedAtMillis
        )
    }

    fun refresh() {
        if (!isFaculty) {
            _uiState.value = _uiState.value.copy(errorMessage = "This workspace is available only to faculty accounts.")
            return
        }
        val repo = repository
        if (repo == null) {
            val current = _uiState.value
            val hasData = current.assignedLoads.isNotEmpty()
            _uiState.value = current.copy(
                isConfigured = false,
                isLoading = false,
                isCached = hasData,
                errorMessage = if (hasData) {
                    "Offline mode: showing your last saved teaching loads. Reconnect to refresh them."
                } else {
                    "Your assigned classes will appear after a secure, approved school API connection is configured and you sync them."
                }
            )
            return
        }
        viewModelScope.launch {
            val previous = _uiState.value
            _uiState.value = previous.copy(isLoading = true, errorMessage = null)
            val result = repo.loads(mine = true)
            _uiState.value = result.fold(
                onSuccess = { loads ->
                    runCatching {
                        val namespace = cacheNamespace ?: return@runCatching
                        offlineStore?.write(namespace, gson.toJson(FacultyCacheSnapshot(loads)))
                    }
                    FacultyWorkspaceState(
                        isConfigured = true,
                        assignedLoads = loads,
                        lastSyncedAtMillis = System.currentTimeMillis()
                    )
                },
                onFailure = { error ->
                    val hasData = previous.assignedLoads.isNotEmpty()
                    previous.copy(
                        isConfigured = true,
                        isLoading = false,
                        isCached = hasData,
                        errorMessage = if (hasData) {
                            "Unable to refresh. Showing your last saved teaching loads. " +
                                (error.message ?: "")
                        } else {
                            error.message ?: "Unable to load your assigned classes."
                        }
                    )
                }
            )
        }
    }

    fun clear() {
        _uiState.value = FacultyWorkspaceState(isConfigured = repository != null && isFaculty)
    }

    private companion object {
        const val CACHE_MAX_AGE_MILLIS = 24L * 60L * 60L * 1000L
    }
}
