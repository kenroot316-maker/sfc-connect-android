package ph.edu.sfc.connect.ui.session

import org.junit.Assert.assertEquals
import org.junit.Test
import ph.edu.sfc.connect.domain.model.AuthenticatedUser

class SessionViewModelTest {

    @Test
    fun missingRepositoryStartsInSignedOutStateWithoutNetworkAccess() {
        val viewModel = SessionViewModel(authRepository = null)

        viewModel.restoreSession()

        assertEquals(SessionUiState.SignedOut, viewModel.uiState.value)
    }

    @Test
    fun restoredSessionCannotBeStartedTwiceWithoutRetry() {
        val viewModel = SessionViewModel(authRepository = null)

        viewModel.restoreSession()
        viewModel.restoreSession()

        assertEquals(SessionUiState.SignedOut, viewModel.uiState.value)
    }

    @Test
    fun authenticatedUserCanBeAcceptedIntoAppSession() {
        val viewModel = SessionViewModel(authRepository = null)
        val user = AuthenticatedUser(
            userId = "test-user",
            email = "student@example.edu",
            role = "STUDENT",
            campusId = "main-campus",
            displayName = "Test Student"
        )

        viewModel.acceptAuthenticatedUser(user)

        assertEquals(SessionUiState.SignedIn(user), viewModel.uiState.value)
    }
}
