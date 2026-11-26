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
    fun onlyRegistrarAndAdministratorsCanWriteEnrollmentRecords() {
        listOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR")
            .forEach { assertTrue("$it should write enrollment records", canWriteEnrollmentRole(it)) }
        listOf("PRINCIPAL", "DEAN", "FACULTY", "STUDENT", "PARENT", "ACCOUNTING", "HR_OFFICER")
            .forEach { assertFalse("$it must remain read-only", canWriteEnrollmentRole(it)) }
    }

    @Test
    fun deniesRolesOutsideEnrollmentControllerReadPolicy() {
        listOf("FACULTY", "STUDENT", "PARENT", "ACCOUNTING", "FFC", "HR_OFFICER", "UNKNOWN", "registrar")
            .forEach { assertFalse("$it must not read SIS records", canReadEnrollmentRole(it)) }
    }
}
