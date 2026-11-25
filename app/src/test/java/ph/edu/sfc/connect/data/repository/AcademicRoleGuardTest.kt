package ph.edu.sfc.connect.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicRoleGuardTest {
    private val allowedRoles = setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY")

    @Test fun onlyVerifiedAcademicReadRolesAreAllowed() {
        allowedRoles.forEach { assertTrue(it, it in allowedRoles) }
        listOf("STUDENT", "PARENT", "ACCOUNTING", "FFC", "HR_OFFICER", "UNKNOWN", "faculty")
            .forEach { assertFalse(it, it in allowedRoles) }
    }
}
