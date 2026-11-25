package ph.edu.sfc.connect.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeDestinationTest {
    @Test
    fun mapsStudentFacultyAndParentRoles() {
        assertEquals(HomeDestination.STUDENT, destinationForRole("STUDENT"))
        assertEquals(HomeDestination.FACULTY, destinationForRole("FACULTY"))
        assertEquals(HomeDestination.PARENT, destinationForRole("PARENT"))
    }

    @Test
    fun mapsCanonicalAdministrativeRoles() {
        listOf(
            "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL",
            "DEAN", "ACCOUNTING", "FFC", "HR_OFFICER"
        ).forEach { role ->
            assertEquals(role, HomeDestination.ADMINISTRATION, destinationForRole(role))
        }
    }

    @Test
    fun unknownRolesDoNotReceiveAnAssumedDashboard() {
        assertEquals(HomeDestination.ACCESS_PENDING, destinationForRole("UNKNOWN_ROLE"))
        assertEquals(HomeDestination.ACCESS_PENDING, destinationForRole(""))
    }

    @Test
    fun roleComparisonIgnoresCaseAndSurroundingWhitespace() {
        assertEquals(HomeDestination.STUDENT, destinationForRole(" student "))
    }
}
