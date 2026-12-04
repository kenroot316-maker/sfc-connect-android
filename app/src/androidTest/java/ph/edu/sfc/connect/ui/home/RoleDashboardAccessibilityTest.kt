package ph.edu.sfc.connect.ui.home

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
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
        composeRule.onNodeWithText("View all").performScrollTo().assertHasClickAction().performClick()
        composeRule.waitForIdle()

        val allCatalogueTitles = setOf(
            "My learning hub", "Teaching workspace", "Family workspace",
            "Assignments & tasks", "Task centre", "Class attendance", "Staff attendance",
            "Gradebook", "Excuse letters", "Excuse review", "Elections & voting",
            "Academic information", "Admissions desk", "Election commission",
            "Assigned election duties", "Finance office", "Faith Formation",
            "Governance audit", "Registrar & SIS", "Network overview", "Updates & inbox"
        )

        val expectations = listOf(
            RoleExpectation("SUPER_ADMIN", setOf(
                "Task centre", "Staff attendance", "Gradebook", "Excuse review",
                "Academic information", "Admissions desk", "Election commission",
                "Finance office", "Faith Formation", "Governance audit", "Registrar & SIS",
                "Network overview", "Updates & inbox"
            )),
            RoleExpectation("CAMPUS_ADMIN", setOf(
                "Task centre", "Staff attendance", "Gradebook", "Excuse review",
                "Academic information", "Admissions desk", "Election commission",
                "Finance office", "Faith Formation", "Governance audit", "Registrar & SIS",
                "Updates & inbox"
            )),
            RoleExpectation("REGISTRAR", setOf(
                "Task centre", "Staff attendance", "Gradebook", "Excuse review",
                "Academic information", "Admissions desk", "Election commission",
                "Registrar & SIS", "Updates & inbox"
            )),
            RoleExpectation("PRINCIPAL", setOf(
                "Task centre", "Staff attendance", "Gradebook", "Excuse review",
                "Academic information", "Admissions desk", "Assigned election duties",
                "Governance audit", "Registrar & SIS", "Updates & inbox"
            )),
            RoleExpectation("DEAN", setOf(
                "Task centre", "Staff attendance", "Gradebook", "Excuse review",
                "Academic information", "Admissions desk", "Assigned election duties",
                "Registrar & SIS", "Updates & inbox"
            )),
            RoleExpectation("FACULTY", setOf(
                "Teaching workspace", "Task centre", "Class attendance", "Staff attendance",
                "Gradebook", "Excuse review", "Elections & voting", "Academic information",
                "Assigned election duties", "Updates & inbox"
            )),
            RoleExpectation("STUDENT", setOf(
                "My learning hub", "Assignments & tasks", "Elections & voting",
                "Assigned election duties", "Updates & inbox"
            )),
            RoleExpectation("PARENT", setOf(
                "Family workspace", "Excuse letters", "Elections & voting",
                "Assigned election duties", "Updates & inbox"
            )),
            RoleExpectation("ACCOUNTING", setOf(
                "Staff attendance", "Finance office", "Updates & inbox"
            )),
            RoleExpectation("FFC", setOf(
                "Staff attendance", "Faith Formation", "Updates & inbox"
            )),
            RoleExpectation("HR_OFFICER", setOf(
                "Staff attendance", "Assigned election duties", "Governance audit",
                "Network overview", "Updates & inbox"
            ))
        )

        expectations.forEach { expectation ->
            composeRule.runOnIdle { currentUser.value = user(expectation.role) }
            composeRule.waitForIdle()

            expectation.visible.forEach { title ->
                composeRule.onNodeWithTag("service-catalog").performScrollToNode(hasText(title))
                composeRule.onNodeWithText(title).assertExists().assertHasClickAction()
            }
            (allCatalogueTitles - expectation.visible).forEach { title ->
                // LazyColumn only composes nearby rows. Scroll-search the full list so
                // an off-screen forbidden service cannot pass as "not found".
                var unexpectedlyVisible = false
                try {
                    composeRule.onNodeWithTag("service-catalog").performScrollToNode(hasText(title))
                    unexpectedlyVisible = true
                } catch (_: AssertionError) {
                    // Expected: the service title is absent from this role's lazy list.
                }
                assertFalse(
                    "${expectation.role} must not expose forbidden service: $title",
                    unexpectedlyVisible
                )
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
        composeRule.onNodeWithTag("account-screen").performScrollToNode(hasText("Sign out"))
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
        val visible: Set<String>
    )
}
