package ph.edu.sfc.connect.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AttendanceSessionRoleGuardTest {
    @Test
    fun sessionAccessMatchesAuthorizedFacultyAndCampusLeadershipRoles() {
        listOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY")
            .forEach { assertTrue("$it should access attendance sessions", canReadAttendanceSessionRole(it)) }
        listOf("STUDENT", "PARENT", "ACCOUNTING", "FFC", "HR_OFFICER", "UNKNOWN", "faculty")
            .forEach { assertFalse("$it must not access campus attendance sessions", canReadAttendanceSessionRole(it)) }
    }

    @Test
    fun attendanceSessionMutationsUseTheSameRestrictedRoleSet() {
        listOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY")
            .forEach { assertTrue("$it should manage allowed class sessions", canWriteAttendanceSessionRole(it)) }
        listOf("STUDENT", "PARENT", "ACCOUNTING", "FFC", "HR_OFFICER")
            .forEach { assertFalse("$it must not open, scan or close class sessions", canWriteAttendanceSessionRole(it)) }
    }
}
