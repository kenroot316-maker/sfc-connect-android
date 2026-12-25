package ph.edu.sfc.connect.ui.admin.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.AdminCampus
import ph.edu.sfc.connect.domain.model.AdminUser
import ph.edu.sfc.connect.domain.repository.AdminUsersRepository

data class AdminOneTimeSecret(
    val heading: String,
    val accountLabel: String,
    val value: String
)

data class AdminUsersUiState(
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val nextSkip: Int = 0,
    val isSaving: Boolean = false,
    val busyUserId: String? = null,
    val users: List<AdminUser> = emptyList(),
    val campuses: List<AdminCampus> = emptyList(),
    val query: String = "",
    val roleFilter: String = "",
    val activeFilter: String = "ALL",
    val errorMessage: String? = null,
    val actionMessage: String? = null,
    val oneTimeSecret: AdminOneTimeSecret? = null
)

class AdminUsersViewModel(
    private val repository: AdminUsersRepository?,
    private val actorRole: String,
    private val currentUserId: String
) : ViewModel() {
    private val canRead = actorRole in setOf("SUPER_ADMIN", "HR_OFFICER", "CAMPUS_ADMIN")
    val canCreateOrUpdate = actorRole in setOf("SUPER_ADMIN", "CAMPUS_ADMIN")
    val canResetPasswords = actorRole in setOf("SUPER_ADMIN", "HR_OFFICER", "CAMPUS_ADMIN")

    val assignableRoles: List<String> = if (actorRole == "SUPER_ADMIN") {
        listOf(
            "SUPER_ADMIN", "HR_OFFICER", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL",
            "DEAN", "FACULTY", "STUDENT", "PARENT", "ACCOUNTING", "FFC"
        )
    } else {
        listOf(
            "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN",
            "FACULTY", "STUDENT", "PARENT", "ACCOUNTING", "FFC"
        )
    }

    private val _uiState = MutableStateFlow(
        AdminUsersUiState(isConfigured = repository != null && canRead)
    )
    val uiState: StateFlow<AdminUsersUiState> = _uiState.asStateFlow()

    fun refresh() {
        val source = repository
        if (!canRead) {
            _uiState.value = _uiState.value.copy(errorMessage = "Your signed-in role cannot access the user directory.")
            return
        }
        if (source == null) {
            _uiState.value = _uiState.value.copy(
                isConfigured = false,
                errorMessage = "User administration is unavailable while offline or before the school API is connected."
            )
            return
        }
        if (_uiState.value.isLoading) return
        val current = _uiState.value
        _uiState.value = current.copy(isConfigured = true, isLoading = true, errorMessage = null)
        viewModelScope.launch {
            val query = current.query.trim().takeIf(String::isNotEmpty)
            val role = current.roleFilter.trim().takeIf(String::isNotEmpty)
            val active = when (current.activeFilter) {
                "ACTIVE" -> true
                "INACTIVE" -> false
                else -> null
            }
            val rows = source.listUsers(query, role, active, PAGE_SIZE, 0)
            val campuses = if (actorRole == "SUPER_ADMIN") source.listCampuses() else Result.success(emptyList())
            val firstPage = rows.getOrDefault(emptyList())
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                isLoadingMore = false,
                users = firstPage,
                hasMore = firstPage.size == PAGE_SIZE,
                nextSkip = firstPage.size,
                campuses = campuses.getOrDefault(_uiState.value.campuses),
                errorMessage = rows.exceptionOrNull()?.message
                    ?: campuses.exceptionOrNull()?.message
            )
        }
    }

    fun updateQuery(value: String) {
        _uiState.value = _uiState.value.copy(query = value.take(120))
    }

    fun updateRoleFilter(value: String) {
        _uiState.value = _uiState.value.copy(roleFilter = value)
    }

    fun updateActiveFilter(value: String) {
        if (value !in setOf("ALL", "ACTIVE", "INACTIVE")) return
        _uiState.value = _uiState.value.copy(activeFilter = value)
    }

    fun search() = refresh()

    fun loadNextPage() {
        val source = repository ?: return
        val current = _uiState.value
        if (!current.hasMore || current.isLoading || current.isLoadingMore) return
        _uiState.value = current.copy(isLoadingMore = true, errorMessage = null)
        viewModelScope.launch {
            val active = when (current.activeFilter) {
                "ACTIVE" -> true
                "INACTIVE" -> false
                else -> null
            }
            source.listUsers(
                current.query.trim().takeIf(String::isNotEmpty),
                current.roleFilter.trim().takeIf(String::isNotEmpty),
                active,
                PAGE_SIZE,
                current.nextSkip
            ).fold(
                onSuccess = { page ->
                    val knownIds = current.users.mapTo(mutableSetOf()) { it.id }
                    val newRows = page.filter { it.id !in knownIds }
                    if (page.isNotEmpty() && newRows.isEmpty()) {
                        _uiState.value = _uiState.value.copy(
                            isLoadingMore = false,
                            hasMore = false,
                            errorMessage = "The school API returned the same page again. Update the backend pagination service before loading accounts beyond the first 300."
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoadingMore = false,
                            users = current.users + newRows,
                            hasMore = page.size == PAGE_SIZE,
                            nextSkip = current.nextSkip + page.size,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoadingMore = false,
                        errorMessage = error.message ?: "Unable to load the next page of accounts."
                    )
                }
            )
        }
    }

    fun createUser(email: String, name: String, role: String, campusId: String?) {
        val source = repository ?: return fail("The account service is not connected.")
        if (!canCreateOrUpdate) return fail("Your role cannot create accounts.")
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        val cleanName = name.trim()
        if (!EMAIL_REGEX.matches(cleanEmail)) return fail("Enter a valid email address.")
        if (cleanName.isBlank() || cleanName.length > 120) return fail("Enter a name up to 120 characters.")
        if (role !in assignableRoles) return fail("Choose a role that your account is permitted to assign.")
        if (role !in NETWORK_ROLES && actorRole == "SUPER_ADMIN" && campusId.isNullOrBlank()) {
            return fail("Choose the campus for this account.")
        }
        if (actorRole == "CAMPUS_ADMIN" && role in NETWORK_ROLES) {
            return fail("Campus administrators cannot create network-level accounts.")
        }

        _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null, actionMessage = null, oneTimeSecret = null)
        viewModelScope.launch {
            source.createUser(cleanEmail, cleanName, role, campusId).fold(
                onSuccess = { created ->
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        users = (listOf(created.user) + _uiState.value.users).distinctBy { it.id },
                        actionMessage = if (created.generatedPassword == null) {
                            "Account created, but no one-time password was returned. Do not deliver credentials until an administrator completes a password reset."
                        } else null,
                        oneTimeSecret = created.generatedPassword?.let {
                            AdminOneTimeSecret("New account password", created.user.email, it)
                        },
                        errorMessage = null
                    )
                    refresh()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(isSaving = false, errorMessage = error.message ?: "The account could not be created.")
                }
            )
        }
    }

    fun updateUser(user: AdminUser, name: String, role: String, campusId: String?, active: Boolean) {
        val source = repository ?: return fail("The account service is not connected.")
        if (!canCreateOrUpdate) return fail("Your role cannot update accounts.")
        if (user.id == currentUserId) return fail("You cannot change your own role or deactivate your own account here.")
        val cleanName = name.trim()
        if (cleanName.isBlank() || cleanName.length > 120) return fail("Enter a name up to 120 characters.")
        if (role !in assignableRoles) return fail("Choose a role that your account is permitted to assign.")
        if (role !in NETWORK_ROLES && actorRole == "SUPER_ADMIN" && campusId.isNullOrBlank()) {
            return fail("Choose a campus for this account.")
        }
        if (actorRole == "CAMPUS_ADMIN" && role in NETWORK_ROLES) {
            return fail("Campus administrators cannot assign network-level roles.")
        }

        _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null, actionMessage = null)
        viewModelScope.launch {
            source.updateUser(user.id, cleanName, role, campusId, active).fold(
                onSuccess = { updated ->
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        users = _uiState.value.users.map { if (it.id == updated.id) updated else it },
                        actionMessage = "Account updated.",
                        errorMessage = null
                    )
                    refresh()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(isSaving = false, errorMessage = error.message ?: "The account could not be updated.")
                }
            )
        }
    }

    fun resetPassword(user: AdminUser) {
        val source = repository ?: return fail("The account service is not connected.")
        if (!canResetPasswords) return fail("Your role cannot reset account passwords.")
        if (user.id == currentUserId) return fail("You cannot reset your own password from this screen.")
        if (user.role in NETWORK_ROLES && actorRole != "SUPER_ADMIN") {
            return fail("Only a super administrator can reset a network-level account password.")
        }
        if (_uiState.value.busyUserId != null) return
        _uiState.value = _uiState.value.copy(
            busyUserId = user.id,
            errorMessage = null,
            actionMessage = null,
            oneTimeSecret = null
        )
        viewModelScope.launch {
            source.resetPassword(user.id).fold(
                onSuccess = { generated ->
                    _uiState.value = _uiState.value.copy(
                        busyUserId = null,
                        oneTimeSecret = AdminOneTimeSecret("One-time password reset", user.email, generated),
                        actionMessage = null,
                        errorMessage = null
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        busyUserId = null,
                        errorMessage = error.message ?: "Password reset failed."
                    )
                }
            )
        }
    }

    fun clearOneTimeSecret() {
        _uiState.value = _uiState.value.copy(oneTimeSecret = null)
    }

    fun clearSensitiveState() {
        _uiState.value = _uiState.value.copy(oneTimeSecret = null)
    }

    fun clear() {
        _uiState.value = AdminUsersUiState(isConfigured = repository != null && canRead)
    }

    private fun fail(message: String) {
        _uiState.value = _uiState.value.copy(errorMessage = message, isSaving = false, busyUserId = null)
    }

    companion object {
        private const val PAGE_SIZE = 300
        private val NETWORK_ROLES = setOf("SUPER_ADMIN", "HR_OFFICER")
        private val EMAIL_REGEX = Regex("^[A-Z0-9.!#$%&'*+/=?^`{|}~-]+@[A-Z0-9](?:[A-Z0-9-]{0,61}[A-Z0-9])?(?:\\.[A-Z0-9](?:[A-Z0-9-]{0,61}[A-Z0-9])?)+$", RegexOption.IGNORE_CASE)
    }
}
