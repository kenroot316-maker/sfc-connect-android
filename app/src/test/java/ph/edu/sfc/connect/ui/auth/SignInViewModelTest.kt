package ph.edu.sfc.connect.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import ph.edu.sfc.connect.domain.model.AuthenticatedUser
import ph.edu.sfc.connect.domain.repository.AuthRepository

class SignInViewModelTest {

    @Test
    fun disabledSignInDoesNotCallRepositoryAndClearsPassword() {
        val repository = RecordingAuthRepository()
        val viewModel = SignInViewModel(repository, signInEnabled = false)
        val password = "secret".toCharArray()

        assertFalse(viewModel.isSignInConfigured)
        viewModel.signIn("student@example.edu", password)

        assertEquals(0, repository.signInCalls)
        assertEquals("Secure sign-in is not configured for this build.", viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isSubmitting)
        assertNull(viewModel.uiState.value.authenticatedUser)
        assertEquals(CharArray(password.size) { '\u0000' }.toList(), password.toList())
    }

    @Test
    fun missingRepositoryNeverAttemptsNetworkAndClearsPassword() {
        val viewModel = SignInViewModel(authRepository = null, signInEnabled = true)
        val password = "secret".toCharArray()

        viewModel.signIn("student@example.edu", password)

        assertEquals("Secure sign-in is not configured for this build.", viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isSubmitting)
        assertNull(viewModel.uiState.value.authenticatedUser)
        assertEquals(CharArray(password.size) { '\u0000' }.toList(), password.toList())
    }

    private class RecordingAuthRepository : AuthRepository {
        var signInCalls = 0

        override suspend fun signIn(email: String, password: CharArray): Result<AuthenticatedUser> {
            signInCalls++
            return Result.failure(IllegalStateException("Not used in this test"))
        }

        override suspend fun currentUser(): Result<AuthenticatedUser?> = Result.success(null)

        override suspend fun signOut(): Result<Unit> = Result.success(Unit)
    }
}
