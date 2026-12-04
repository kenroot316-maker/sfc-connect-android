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
    fun portalDemoPaymentsAreAvailableOnlyToStudentsAndParents() {
        assertTrue(canUsePortalDemoPaymentRole("STUDENT"))
        assertTrue(canUsePortalDemoPaymentRole("PARENT"))
        listOf("ACCOUNTING", "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN",
            "FACULTY", "FFC", "HR_OFFICER", "UNKNOWN").forEach {
            assertFalse("$it must not use portal demo payments", canUsePortalDemoPaymentRole(it))
        }
        assertTrue(canUsePortalDemoPaymentRole(" parent "))
    }

    @Test
    fun financeOfficeRoleCheckNormalizesCaseAndWhitespace() {
        assertTrue(canUseFinanceOfficeRole(" accounting "))
        assertFalse(canUseFinanceOfficeRole(" registrar "))
    }
}
