package ph.edu.sfc.connect.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StaffAttendanceRoleGuardTest {
    @Test
    fun staffWorkspaceExcludesStudentAndParentAccounts() {
        listOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY", "ACCOUNTING", "FFC", "HR_OFFICER")
            .forEach { assertTrue("$it should be able to view its own staff attendance", canReadStaffAttendanceWorkspaceRole(it)) }
        listOf("STUDENT", "PARENT", "UNKNOWN", "student")
            .forEach { assertFalse("$it must not see staff attendance", canReadStaffAttendanceWorkspaceRole(it)) }
    }

    @Test
    fun campusDailyOverviewMatchesBackendOversightRoles() {
        listOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")
            .forEach { assertTrue("$it can read campus staff attendance", canReadStaffAttendanceDayRole(it)) }
        listOf("FACULTY", "HR_OFFICER", "ACCOUNTING", "FFC", "STUDENT", "PARENT")
            .forEach { assertFalse("$it cannot read the campus staff attendance roster", canReadStaffAttendanceDayRole(it)) }
    }

    @Test
    fun selfScanMatchesBackendAttendanceScannerRoles() {
        listOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY")
            .forEach { assertTrue("$it can use the staff scan endpoint", canScanStaffAttendanceRole(it)) }
        listOf("HR_OFFICER", "ACCOUNTING", "FFC", "STUDENT", "PARENT")
            .forEach { assertFalse("$it cannot use the staff scan endpoint", canScanStaffAttendanceRole(it)) }
    }
}
