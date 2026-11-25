package ph.edu.sfc.connect.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ph.edu.sfc.connect.domain.model.AuthenticatedUser
import ph.edu.sfc.connect.domain.repository.AuthRepository

/**
 * Screen-level state holder. It deliberately receives its repository and
 * configuration from the composition root; it never selects a production URL.
 */
class SignInViewModel(
    private val authRepository: AuthRepository?,
    private val signInEnabled: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()
    val isSignInConfigured: Boolean
        get() = signInEnabled && authRepository != null

    fun signIn(email: String, password: CharArray) {
        if (!signInEnabled || authRepository == null) {
            password.fill('\u0000')
            _uiState.value = _uiState.value.copy(
                errorMessage = "Secure sign-in is not configured for this build."
            )
            return
        }
        if (_uiState.value.isSubmitting) {
            password.fill('\u0000')
            return
        }

        _uiState.value = _uiState.value.copy(isSubmitting = true, errorMessage = null)
        viewModelScope.launch {
            val result = try {
                authRepository.signIn(email, password)
            } finally {
                password.fill('\u0000')
            }
            _uiState.value = result.fold(
                onSuccess = { user -> SignInUiState(authenticatedUser = user) },
                onFailure = { error ->
                    SignInUiState(errorMessage = error.message ?: "Sign-in failed. Please try again.")
                }
            )
        }
    }

    fun consumeAuthenticatedUser(): AuthenticatedUser? {
        val user = _uiState.value.authenticatedUser
        if (user != null) _uiState.value = SignInUiState()
        return user
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}

data class SignInUiState(
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val authenticatedUser: AuthenticatedUser? = null
)
