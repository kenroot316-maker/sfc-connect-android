package ph.edu.sfc.connect.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.AuthenticatedUser
import ph.edu.sfc.connect.domain.repository.AuthRepository

/**
 * Owns the app-wide session lifecycle. Call restoreSession() once from the
 * application entry point; the repository validates saved tokens with /me.
 */
class SessionViewModel(
    private val authRepository: AuthRepository?
) : ViewModel() {

    private val _uiState = MutableStateFlow<SessionUiState>(SessionUiState.Loading)
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    private var restoreStarted = false

    fun restoreSession() {
        if (restoreStarted) return
        restoreStarted = true
        val repository = authRepository
        if (repository == null) {
            _uiState.value = SessionUiState.SignedOut
            return
        }
        viewModelScope.launch {
            _uiState.value = SessionUiState.Loading
            repository.currentUser().fold(
                onSuccess = { user ->
                    _uiState.value = user?.let(SessionUiState::SignedIn)
                        ?: SessionUiState.SignedOut
                },
                onFailure = { error ->
                    _uiState.value = SessionUiState.Unavailable(
                        error.message ?: "Unable to verify your session. Check your connection and try again."
                    )
                }
            )
        }
    }

    fun acceptAuthenticatedUser(user: AuthenticatedUser) {
        _uiState.value = SessionUiState.SignedIn(user)
    }

    fun signOut() {
        if (_uiState.value == SessionUiState.SigningOut) return
        viewModelScope.launch {
            _uiState.value = SessionUiState.SigningOut
            val repository = authRepository
            if (repository == null) {
                _uiState.value = SessionUiState.SignedOut
                return@launch
            }
            repository.signOut().fold(
                onSuccess = { _uiState.value = SessionUiState.SignedOut },
                onFailure = { error ->
                    _uiState.value = SessionUiState.SignOutFailed(
                        error.message ?: "Unable to clear this session on the device."
                    )
                }
            )
        }
    }

    fun retryRestore() {
        restoreStarted = false
        restoreSession()
    }
}

sealed interface SessionUiState {
    data object Loading : SessionUiState
    data object SignedOut : SessionUiState
    data object SigningOut : SessionUiState
    data class SignedIn(val user: AuthenticatedUser) : SessionUiState
    data class Unavailable(val message: String) : SessionUiState
    data class SignOutFailed(val message: String) : SessionUiState
}
