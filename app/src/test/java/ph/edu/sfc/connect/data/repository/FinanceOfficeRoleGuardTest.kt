package ph.edu.sfc.connect.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceOfficeRoleGuardTest {
    @Test
    fun financeOfficeAccessMatchesBackendAllowList() {
        assertTrue(canUseFinanceOfficeRole("ACCOUNTING"))
        assertTrue(canUseFinanceOfficeRole("SUPER_ADMIN"))
        assertTrue(canUseFinanceOfficeRole("CAMPUS_ADMIN"))
        listOf("REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY", "STUDENT", "PARENT", "FFC", "HR_OFFICER", "UNKNOWN")
            .forEach { assertFalse("$it must not access finance operations", canUseFinanceOfficeRole(it)) }
    }

    @Test
    fun financeOfficeRoleCheckNormalizesCaseAndWhitespace() {
        assertTrue(canUseFinanceOfficeRole(" accounting "))
        assertFalse(canUseFinanceOfficeRole(" registrar "))
    }
}
