package ph.edu.sfc.connect.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicRoleGuardTest {
    @Test fun onlyBackendAcademicReadRolesAreAllowed() {
        listOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY")
            .forEach { assertTrue(it, canReadAcademicCatalogueRole(it)) }
        listOf("STUDENT", "PARENT", "ACCOUNTING", "FFC", "HR_OFFICER", "UNKNOWN", "faculty", "")
            .forEach { assertFalse(it, canReadAcademicCatalogueRole(it)) }
    }
}
