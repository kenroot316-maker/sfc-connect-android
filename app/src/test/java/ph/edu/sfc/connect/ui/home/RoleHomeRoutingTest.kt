package ph.edu.sfc.connect.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test
import ph.edu.sfc.connect.domain.model.AuthenticatedUser
import ph.edu.sfc.connect.domain.model.HomeDestination
import ph.edu.sfc.connect.domain.model.destinationForRole

class RoleHomeRoutingTest {
    @Test
    fun eachSupportedAccountRoleGetsItsPresentationDestination() {
        val cases = mapOf(
            "STUDENT" to HomeDestination.STUDENT,
            "FACULTY" to HomeDestination.FACULTY,
            "PARENT" to HomeDestination.PARENT,
            "SUPER_ADMIN" to HomeDestination.ADMINISTRATION,
            "CAMPUS_ADMIN" to HomeDestination.ADMINISTRATION,
            "REGISTRAR" to HomeDestination.ADMINISTRATION,
            "PRINCIPAL" to HomeDestination.ADMINISTRATION,
            "DEAN" to HomeDestination.ADMINISTRATION,
            "ACCOUNTING" to HomeDestination.ADMINISTRATION,
            "FFC" to HomeDestination.ADMINISTRATION,
            "HR_OFFICER" to HomeDestination.ADMINISTRATION
        )
        cases.forEach { (role, expected) ->
            assertEquals(expected, destinationForRole(role))
        }
    }


    @Test
    fun assignedElectionDutiesAreLimitedToTheExplicitAppointedRoleAllowlist() {
        val allowed = setOf("PRINCIPAL", "DEAN", "FACULTY", "STUDENT", "PARENT", "HR_OFFICER")
        val canonicalRoles = listOf(
            "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN",
            "FACULTY", "STUDENT", "PARENT", "ACCOUNTING", "FFC", "HR_OFFICER"
        )
        canonicalRoles.forEach { role ->
            assertEquals("$role assigned-election visibility", role in allowed, canReadAssignedElectionDuties(role))
        }
    }

    @Test
    fun unknownAndNonCanonicalRolesCannotSeeAssignedElectionDuties() {
        assertEquals(false, canReadAssignedElectionDuties("UNKNOWN_ROLE"))
        assertEquals(false, canReadAssignedElectionDuties(" student "))
    }

    @Test
    fun unknownRoleRemainsUnassigned() {
        val user = AuthenticatedUser(
            userId = "u-1",
            email = "unknown@example.edu",
            role = "NEW_ROLE",
            campusId = null,
            displayName = null
        )
        assertEquals(HomeDestination.ACCESS_PENDING, destinationForRole(user.role))
    }
}
