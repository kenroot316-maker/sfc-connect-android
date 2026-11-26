package ph.edu.sfc.connect.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnrollmentRoleGuardTest {
    @Test
    fun permitsExactlyTheBackendEnrollmentReadRoles() {
        listOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")
            .forEach { assertTrue("$it should read SIS records", canReadEnrollmentRole(it)) }
    }

    @Test
    fun deniesRolesOutsideEnrollmentControllerReadPolicy() {
        listOf("FACULTY", "STUDENT", "PARENT", "ACCOUNTING", "FFC", "HR_OFFICER", "UNKNOWN", "registrar")
            .forEach { assertFalse("$it must not read SIS records", canReadEnrollmentRole(it)) }
    }
}
