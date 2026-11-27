package ph.edu.sfc.connect.ui.home

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ph.edu.sfc.connect.domain.model.AuthenticatedUser

/**
 * Emulator UI coverage of the role dashboard's accessible service catalogue.
 * It verifies exposed text semantics and click actions for all 11 role identities.
 */
@RunWith(AndroidJUnit4::class)
class RoleDashboardAccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun eachSchoolRoleSeesOnlyItsExpectedWorkspaceLinksAtLargeFontScale() {
        val currentUser = mutableStateOf(user("SUPER_ADMIN"))
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 1.5f)) {
                RoleHomeScreen(
                    user = currentUser.value,
                    onSignOut = {},
                    repositories = null
                )
            }
        }

        // Use the real Home -> Services control. It is a labelled TalkBack action.
        composeRule.onNodeWithText("View all").assertHasClickAction().performClick()
        composeRule.waitForIdle()

        val expectations = listOf(
            RoleExpectation(
                "SUPER_ADMIN",
                setOf("Finance office", "Faith Formation", "Governance audit", "Registrar & SIS", "Network overview", "Staff attendance"),
                emptySet()
            ),
            RoleExpectation(
                "CAMPUS_ADMIN",
                setOf("Finance office", "Faith Formation", "Governance audit", "Registrar & SIS", "Staff attendance"),
                setOf("Network overview")
            ),
            RoleExpectation(
                "REGISTRAR",
                setOf("Admissions desk", "Registrar & SIS", "Election commission", "Academic information", "Gradebook", "Staff attendance"),
                setOf("Network overview", "Finance office", "Faith Formation")
            ),
            RoleExpectation(
                "PRINCIPAL",
                setOf("Admissions desk", "Registrar & SIS", "Governance audit", "Gradebook", "Staff attendance"),
                setOf("Finance office", "Network overview", "Faith Formation")
            ),
            RoleExpectation(
                "DEAN",
                setOf("Admissions desk", "Registrar & SIS", "Gradebook", "Staff attendance"),
                setOf("Governance audit", "Finance office", "Network overview")
            ),
            RoleExpectation(
                "FACULTY",
                setOf("Teaching workspace", "Task centre", "Class attendance", "Gradebook", "Excuse review", "Staff attendance"),
                setOf("Finance office", "Faith Formation", "Registrar & SIS", "Admissions desk")
            ),
            RoleExpectation(
                "STUDENT",
                setOf("My learning hub", "Assignments & tasks", "Elections & voting"),
                setOf("Finance office", "Faith Formation", "Registrar & SIS", "Admissions desk", "Staff attendance", "Gradebook")
            ),
            RoleExpectation(
                "PARENT",
                setOf("Family workspace", "Excuse letters", "Elections & voting"),
                setOf("Finance office", "Faith Formation", "Registrar & SIS", "Admissions desk", "Staff attendance", "Assignments & tasks")
            ),
            RoleExpectation(
                "ACCOUNTING",
                setOf("Finance office", "Staff attendance"),
                setOf("Faith Formation", "Registrar & SIS", "Admissions desk", "Network overview")
            ),
            RoleExpectation(
                "FFC",
                setOf("Faith Formation", "Staff attendance"),
                setOf("Finance office", "Registrar & SIS", "Admissions desk", "Network overview")
            ),
            RoleExpectation(
                "HR_OFFICER",
                setOf("Governance audit", "Network overview", "Staff attendance"),
                setOf("Finance office", "Faith Formation", "Registrar & SIS", "Admissions desk")
            )
        )

        expectations.forEach { expectation ->
            composeRule.runOnIdle { currentUser.value = user(expectation.role) }
            composeRule.waitForIdle()

            expectation.visible.forEach { title ->
                composeRule.onNodeWithTag("service-catalog").performScrollToNode(hasText(title))
                composeRule.onNodeWithText(title).assertExists().assertHasClickAction()
            }
            expectation.hidden.forEach { title ->
                composeRule.onNodeWithText(title).assertDoesNotExist()
            }
        }
    }

    @Test
    fun signedInOfflineProfileAnnouncesReadOnlyModeAndSignOutAction() {
        composeRule.setContent {
            RoleHomeScreen(
                user = user("STUDENT", offline = true),
                onSignOut = {},
                repositories = null
            )
        }
        composeRule.onNodeWithText("Profile").performClick()
        composeRule.onNodeWithText("Offline viewing mode").assertExists()
        composeRule.onNodeWithText("Sign out").assertHasClickAction()
    }

    private fun user(role: String, offline: Boolean = false) = AuthenticatedUser(
        userId = "isolated-qa-$role",
        email = "${role.lowercase()}@qa.example.test",
        role = role,
        campusId = "qa-campus-a",
        displayName = "QA ${role.replace('_', ' ')}",
        isOfflineSession = offline
    )

    private data class RoleExpectation(
        val role: String,
        val visible: Set<String>,
        val hidden: Set<String>
    )
}
