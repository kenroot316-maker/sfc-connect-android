package ph.edu.sfc.connect.ui.academic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.data.repository.canReadAcademicCatalogueRole
import ph.edu.sfc.connect.data.security.EncryptedOfflineStore
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.AcademicDataRepository

data class AcademicUiState(
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val years: List<AcademicYear> = emptyList(),
    val sections: List<AcademicSection> = emptyList(),
    val subjects: List<AcademicSubject> = emptyList(),
    val faculty: List<AcademicFacultyMember> = emptyList(),
    val loads: List<AcademicLoad> = emptyList(),
    val isCached: Boolean = false,
    val lastSyncedAtMillis: Long? = null
) {
    val hasRecords: Boolean
        get() = years.isNotEmpty() || sections.isNotEmpty() || subjects.isNotEmpty() ||
            faculty.isNotEmpty() || loads.isNotEmpty()
}

private data class AcademicCacheSnapshot(
    val years: List<AcademicYear>,
    val sections: List<AcademicSection>,
    val subjects: List<AcademicSubject>,
    val faculty: List<AcademicFacultyMember>,
    val loads: List<AcademicLoad>
)

class AcademicViewModel(
    private val repository: AcademicDataRepository? = null,
    role: String,
    private val offlineStore: EncryptedOfflineStore? = null,
    private val cacheNamespace: String? = null
) : ViewModel() {
    private val gson = Gson()
    private val allowed = canReadAcademicCatalogueRole(role)
    private val _uiState = MutableStateFlow(
        AcademicUiState(isConfigured = repository != null && allowed)
    )
    val uiState: StateFlow<AcademicUiState> = _uiState.asStateFlow()

    init {
        restoreCachedSnapshot()
    }

    private fun restoreCachedSnapshot() {
        val namespace = cacheNamespace ?: return
        val saved = runCatching { offlineStore?.read(namespace, CACHE_MAX_AGE_MILLIS) }.getOrNull() ?: return
        val snapshot = runCatching { gson.fromJson(saved.json, AcademicCacheSnapshot::class.java) }.getOrNull() ?: return
        _uiState.value = _uiState.value.copy(
            years = snapshot.years.orEmpty(),
            sections = snapshot.sections.orEmpty(),
            subjects = snapshot.subjects.orEmpty(),
            faculty = snapshot.faculty.orEmpty(),
            loads = snapshot.loads.orEmpty(),
            isCached = true,
            lastSyncedAtMillis = saved.savedAtMillis
        )
    }

    fun refresh() {
        val repo = repository
        if (!allowed) {
            _uiState.value = _uiState.value.copy(errorMessage = "Your account is not permitted to view the academic catalogue.")
            return
        }
        if (repo == null) {
            val current = _uiState.value
            _uiState.value = current.copy(
                isConfigured = false,
                isLoading = false,
                isCached = current.hasRecords,
                errorMessage = if (current.hasRecords) {
                    "Offline mode: showing the last saved academic catalogue. Reconnect to refresh it."
                } else {
                    "Academic services will be available after a secure, approved school API connection is configured and you sync them."
                }
            )
            return
        }
        viewModelScope.launch {
            val previous = _uiState.value
            _uiState.value = previous.copy(isLoading = true, errorMessage = null)
            val yearsResult = repo.academicYears()
            val sectionsResult = repo.sections()
            val subjectsResult = repo.subjects()
            val facultyResult = repo.faculty()
            val loadsResult = repo.loads()
            val results = listOf(yearsResult, sectionsResult, subjectsResult, facultyResult, loadsResult)
            val failures = results.mapNotNull { it.exceptionOrNull() }
            val successCount = results.count { it.isSuccess }
            val years = yearsResult.getOrNull() ?: previous.years
            val sections = sectionsResult.getOrNull() ?: previous.sections
            val subjects = subjectsResult.getOrNull() ?: previous.subjects
            val faculty = facultyResult.getOrNull() ?: previous.faculty
            val loads = loadsResult.getOrNull() ?: previous.loads
            val syncedAt = if (successCount > 0) System.currentTimeMillis() else previous.lastSyncedAtMillis
            val snapshot = AcademicCacheSnapshot(years, sections, subjects, faculty, loads)

            if (successCount > 0 && snapshotHasRecords(snapshot)) {
                runCatching {
                    val namespace = cacheNamespace ?: return@runCatching
                    offlineStore?.write(namespace, gson.toJson(snapshot))
                }
            }

            _uiState.value = AcademicUiState(
                isConfigured = true,
                isLoading = false,
                errorMessage = failures.firstOrNull()?.message,
                years = years,
                sections = sections,
                subjects = subjects,
                faculty = faculty,
                loads = loads,
                isCached = failures.isNotEmpty() && snapshotHasRecords(snapshot),
                lastSyncedAtMillis = syncedAt
            )
        }
    }

    private fun snapshotHasRecords(snapshot: AcademicCacheSnapshot): Boolean =
        snapshot.years.isNotEmpty() || snapshot.sections.isNotEmpty() ||
            snapshot.subjects.isNotEmpty() || snapshot.faculty.isNotEmpty() ||
            snapshot.loads.isNotEmpty()

    fun clear() {
        _uiState.value = AcademicUiState(isConfigured = repository != null && allowed)
    }

    private companion object {
        const val CACHE_MAX_AGE_MILLIS = 24L * 60L * 60L * 1000L
    }
}
