package ph.edu.sfc.connect.data.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ph.edu.sfc.connect.data.repository.RoleAccessPolicy

class SessionAccessPolicyTest {
    @Test
    fun everyOfflineRoleIsPreventedFromCreatingLiveWorkspaceRepositories() {
        RoleAccessPolicy.qaRoles.forEach { role ->
            assertFalse(
                "$role offline session must remain read-only",
                canUseAuthenticatedWorkspaceApi("https://i-learn-qa-api.vercel.app/", isOfflineSession = true)
            )
        }
    }

    @Test
    fun authenticatedWorkspaceRepositoriesRequireAConfiguredApiAndAnOnlineSession() {
        assertTrue(canUseAuthenticatedWorkspaceApi("https://i-learn-qa-api.vercel.app/", isOfflineSession = false))
        assertFalse(canUseAuthenticatedWorkspaceApi("", isOfflineSession = false))
        assertFalse(canUseAuthenticatedWorkspaceApi("   ", isOfflineSession = false))
        assertFalse(canUseAuthenticatedWorkspaceApi("", isOfflineSession = true))
    }
}
