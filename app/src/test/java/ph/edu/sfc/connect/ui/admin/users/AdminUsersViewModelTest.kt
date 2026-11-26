package ph.edu.sfc.connect.ui.admin.users

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminUsersViewModelTest {
    @Test
    fun superAdminCanAssignNetworkAndCampusRoles() {
        val viewModel = AdminUsersViewModel(repository = null, actorRole = "SUPER_ADMIN", currentUserId = "me")

        assertTrue(viewModel.canCreateOrUpdate)
        assertTrue(viewModel.canResetPasswords)
        assertTrue(viewModel.assignableRoles.contains("SUPER_ADMIN"))
        assertTrue(viewModel.assignableRoles.contains("HR_OFFICER"))
        assertTrue(viewModel.assignableRoles.contains("STUDENT"))
    }

    @Test
    fun campusAdminCannotAssignOrCreateNetworkRoles() {
        val viewModel = AdminUsersViewModel(repository = null, actorRole = "CAMPUS_ADMIN", currentUserId = "me")

        assertTrue(viewModel.canCreateOrUpdate)
        assertFalse(viewModel.assignableRoles.contains("SUPER_ADMIN"))
        assertFalse(viewModel.assignableRoles.contains("HR_OFFICER"))
        assertTrue(viewModel.assignableRoles.contains("REGISTRAR"))
        assertTrue(viewModel.assignableRoles.contains("STUDENT"))
    }

    @Test
    fun hrCanReadAndResetButCannotCreateOrUpdateAccounts() {
        val viewModel = AdminUsersViewModel(repository = null, actorRole = "HR_OFFICER", currentUserId = "hr")

        assertFalse(viewModel.canCreateOrUpdate)
        assertTrue(viewModel.canResetPasswords)
        assertTrue(viewModel.assignableRoles.isNotEmpty())
    }

    @Test
    fun unsupportedRolesFailClosed() {
        val viewModel = AdminUsersViewModel(repository = null, actorRole = "STUDENT", currentUserId = "student")

        assertFalse(viewModel.canCreateOrUpdate)
        assertFalse(viewModel.canResetPasswords)
        assertTrue(viewModel.assignableRoles.isNotEmpty())
        viewModel.refresh()
        assertNotNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun accountCreationDoesNotProceedWithoutAuthenticatedRepository() {
        val viewModel = AdminUsersViewModel(repository = null, actorRole = "SUPER_ADMIN", currentUserId = "root")

        viewModel.createUser(
            email = "new.staff@example.edu",
            name = "New Staff",
            role = "FACULTY",
            campusId = "campus-1"
        )

        assertFalse(viewModel.uiState.value.isSaving)
        assertNotNull(viewModel.uiState.value.errorMessage)
        assertEquals(null, viewModel.uiState.value.oneTimeSecret)
    }
}
