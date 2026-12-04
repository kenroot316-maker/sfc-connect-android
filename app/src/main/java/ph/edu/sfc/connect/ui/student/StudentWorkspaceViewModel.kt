package ph.edu.sfc.connect.ui.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.data.security.EncryptedOfflineStore
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.FinanceRepository
import ph.edu.sfc.connect.domain.repository.StudentPortalRepository

data class StudentWorkspaceState(
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val profile: StudentPortalData? = null,
    val schedule: StudentScheduleData? = null,
    val grades: StudentGradesData? = null,
    val attendance: StudentAttendanceData? = null,
    val finance: StudentFinanceData? = null,
    val isCached: Boolean = false,
    val lastSyncedAtMillis: Long? = null,
    val financeStatement: StudentFinanceStatement? = null,
    val financeStatementError: String? = null,
    val portalPayment: FinancePortalPayment? = null,
    val isPortalPaymentBusy: Boolean = false,
    val portalPaymentError: String? = null
) {
    val hasRecords: Boolean
        get() = profile != null || schedule != null || grades != null || attendance != null ||
            finance != null || financeStatement != null
}

private data class StudentWorkspaceCacheSnapshot(
    val profile: StudentPortalData?,
    val schedule: StudentScheduleData?,
    val grades: StudentGradesData?,
    val attendance: StudentAttendanceData?,
    val finance: StudentFinanceData? = null,
    val financeStatement: StudentFinanceStatement? = null
)

class StudentWorkspaceViewModel(
    private val repository: StudentPortalRepository? = null,
    private val role: String,
    private val offlineStore: EncryptedOfflineStore? = null,
    private val cacheNamespace: String? = null,
    private val financeRepository: FinanceRepository? = null
) : ViewModel() {
    private val gson = Gson()
    private val isStudent = role == "STUDENT"
    private val _uiState = MutableStateFlow(
        StudentWorkspaceState(isConfigured = repository != null && isStudent)
    )
    val uiState: StateFlow<StudentWorkspaceState> = _uiState.asStateFlow()

    init {
        restoreCachedSnapshot()
    }

    private fun restoreCachedSnapshot() {
        val namespace = cacheNamespace ?: return
        val saved = runCatching {
            offlineStore?.read(namespace, CACHE_MAX_AGE_MILLIS)
        }.getOrNull() ?: return
        val snapshot = runCatching {
            gson.fromJson(saved.json, StudentWorkspaceCacheSnapshot::class.java)
        }.getOrNull() ?: return
        _uiState.value = _uiState.value.copy(
            profile = snapshot.profile,
            schedule = snapshot.schedule,
            grades = snapshot.grades,
            attendance = snapshot.attendance,
            finance = snapshot.finance,
            financeStatement = snapshot.financeStatement,
            isCached = true,
            lastSyncedAtMillis = saved.savedAtMillis
        )
    }

    fun refresh() {
        if (!isStudent) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "This learning workspace is available only to student accounts."
            )
            return
        }
        val repo = repository
        if (repo == null) {
            val current = _uiState.value
            _uiState.value = current.copy(
                isConfigured = false,
                isLoading = false,
                isCached = current.hasRecords,
                errorMessage = if (current.hasRecords) {
                    "Offline mode: showing your last saved school records. Reconnect to refresh them."
                } else {
                    "Your learning records are not available offline yet. They will appear after a secure, approved school API connection is configured and you sync them."
                }
            )
            return
        }
        viewModelScope.launch {
            val previous = _uiState.value
            _uiState.value = previous.copy(isLoading = true, errorMessage = null)
            val results = coroutineScope {
                val profile = async { repo.loadProfile() }
                val schedule = async { repo.loadSchedule() }
                val grades = async { repo.loadGrades() }
                val attendance = async { repo.loadAttendance() }
                val finance = async { repo.loadFinance() }
                listOf(profile.await(), schedule.await(), grades.await(), attendance.await(), finance.await())
            }
            val failures = results.filter { it.isFailure }
            val successCount = results.count { it.isSuccess }
            val profile = results[0].getOrNull() as? StudentPortalData ?: previous.profile
            val schedule = results[1].getOrNull() as? StudentScheduleData ?: previous.schedule
            val grades = results[2].getOrNull() as? StudentGradesData ?: previous.grades
            val attendance = results[3].getOrNull() as? StudentAttendanceData ?: previous.attendance
            val finance = results[4].getOrNull() as? StudentFinanceData ?: previous.finance

            // The profile ID is returned by I-LEARN after resolving the signed-in
            // student's identity from the authenticated session. Never use userId here.
            val studentId = profile?.studentId?.takeIf(String::isNotBlank)
            val statementResult = if (studentId != null && financeRepository != null) {
                runCatching { financeRepository.loadStatement(studentId) }.getOrNull()
            } else {
                null
            }
            val financeStatement = statementResult?.getOrNull() ?: previous.financeStatement
            val financeStatementError = when {
                financeRepository == null -> previous.financeStatementError
                studentId == null -> "A linked student record is not available for detailed finance lookup."
                statementResult?.isFailure == true -> statementResult.exceptionOrNull()?.message
                    ?: "Detailed finance statement is temporarily unavailable."
                else -> null
            }

            val hasRecords = profile != null || schedule != null || grades != null || attendance != null ||
                finance != null || financeStatement != null
            val syncedAt = if (successCount > 0 || statementResult?.isSuccess == true) {
                System.currentTimeMillis()
            } else {
                previous.lastSyncedAtMillis
            }

            if ((successCount > 0 || statementResult?.isSuccess == true) && hasRecords) {
                runCatching {
                    val namespace = cacheNamespace ?: return@runCatching
                    offlineStore?.write(
                        namespace,
                        gson.toJson(
                            StudentWorkspaceCacheSnapshot(
                                profile, schedule, grades, attendance, finance, financeStatement
                            )
                        )
                    )
                }
            }

            _uiState.value = StudentWorkspaceState(
                isConfigured = true,
                isLoading = false,
                profile = profile,
                schedule = schedule,
                grades = grades,
                attendance = attendance,
                finance = finance,
                financeStatement = financeStatement,
                financeStatementError = financeStatementError,
                isCached = failures.isNotEmpty() && hasRecords,
                lastSyncedAtMillis = syncedAt,
                errorMessage = failures.firstOrNull()?.exceptionOrNull()?.message
            )
        }
    }

    fun startPortalDemoPayment(assessmentId: String, amount: Double, method: String) {
        if (!isStudent) {
            _uiState.value = _uiState.value.copy(portalPaymentError = "Only student accounts can use this payment workspace.")
            return
        }
        val repo = financeRepository
        val statement = _uiState.value.financeStatement
        val allowedBalance = statement?.items?.filter { it.assessmentId == assessmentId }?.sumOf { it.outstanding } ?: 0.0
        val normalizedMethod = method.trim().uppercase()
        if (repo == null) {
            _uiState.value = _uiState.value.copy(portalPaymentError = "The demo payment service is unavailable while offline.")
            return
        }
        if (assessmentId.isBlank() || allowedBalance <= 0.005 || !amount.isFinite() || amount <= 0.0 ||
            amount > allowedBalance + 0.005 || normalizedMethod !in setOf("GCASH", "MAYA")) {
            _uiState.value = _uiState.value.copy(portalPaymentError = "The selected fee or amount is no longer valid. Refresh the statement and try again.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isPortalPaymentBusy = true, portalPayment = null, portalPaymentError = null)
            val result = repo.initiatePortalDemoPayment(FinancePortalPaymentInput(assessmentId, amount, normalizedMethod))
            _uiState.value = _uiState.value.copy(
                isPortalPaymentBusy = false,
                portalPayment = result.getOrNull(),
                portalPaymentError = result.exceptionOrNull()?.message
            )
        }
    }

    fun confirmPortalDemoPayment() {
        if (!isStudent) return
        val repo = financeRepository ?: return
        val current = _uiState.value
        val pending = current.portalPayment ?: return
        if (pending.status != "PENDING") return
        val studentId = current.financeStatement?.studentId ?: current.profile?.studentId
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isPortalPaymentBusy = true, portalPaymentError = null)
            val result = repo.confirmPortalDemoPayment(pending.id)
            if (result.isFailure) {
                _uiState.value = _uiState.value.copy(
                    isPortalPaymentBusy = false,
                    portalPaymentError = result.exceptionOrNull()?.message ?: "The demo payment could not be confirmed."
                )
                return@launch
            }
            val confirmed = result.getOrThrow()
            val refreshed = studentId?.let { repo.loadStatement(it) }
            _uiState.value = _uiState.value.copy(
                isPortalPaymentBusy = false,
                portalPayment = confirmed,
                portalPaymentError = null,
                financeStatement = refreshed?.getOrNull() ?: _uiState.value.financeStatement,
                financeStatementError = if (refreshed?.isFailure == true) {
                    "Demo payment confirmed. The updated statement could not be refreshed yet."
                } else null
            )
        }
    }

    fun clearPortalDemoPayment() {
        if (_uiState.value.isPortalPaymentBusy) return
        _uiState.value = _uiState.value.copy(portalPayment = null, portalPaymentError = null)
    }

    fun clear() {
        _uiState.value = StudentWorkspaceState(isConfigured = repository != null && isStudent)
    }

    private companion object {
        const val CACHE_MAX_AGE_MILLIS = 24L * 60L * 60L * 1000L
    }
}
