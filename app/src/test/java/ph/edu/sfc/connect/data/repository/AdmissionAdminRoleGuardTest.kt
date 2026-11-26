package ph.edu.sfc.connect.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdmissionAdminRoleGuardTest {
    @Test
    fun allowsOnlyTheBackendAdmissionsReadRoles() {
        listOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")
            .forEach { assertTrue("$it should read admissions", canReadAdmissionsRole(it)) }
    }

    @Test
    fun deniesRolesNotListedByAdmissionsController() {
        listOf("FACULTY", "STUDENT", "PARENT", "ACCOUNTING", "FFC", "HR_OFFICER", "UNKNOWN", "registrar")
            .forEach { assertFalse("$it must not read admissions", canReadAdmissionsRole(it)) }
    }

    @Test
    fun restrictsAllAdmissionsMutationsToRegistrarAndAdministrators() {
        listOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR")
            .forEach { assertTrue("$it should write admissions", canWriteAdmissionsRole(it)) }
        listOf("PRINCIPAL", "DEAN", "FACULTY", "STUDENT", "PARENT", "ACCOUNTING", "FFC", "HR_OFFICER", "UNKNOWN", "registrar")
            .forEach { assertFalse("$it must not write admissions", canWriteAdmissionsRole(it)) }
    }
}
