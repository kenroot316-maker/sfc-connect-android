package ph.edu.sfc.connect.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Exhaustive mobile-side role matrix. API RBAC remains the real authorization boundary. */
class RoleAccessPolicyMatrixTest {
    @Test
    fun qaMatrixContainsExactlyTheElevenCanonicalSchoolRoles() {
        assertEquals(11, RoleAccessPolicy.qaRoles.size)
        assertEquals(11, RoleAccessPolicy.qaRoles.toSet().size)
        assertEquals(
            setOf(
                "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN",
                "FACULTY", "STUDENT", "PARENT", "ACCOUNTING", "FFC", "HR_OFFICER"
            ),
            RoleAccessPolicy.qaRoles.toSet()
        )
    }

    @Test
    fun academicAndRegistrarAccessMatchesTheExpectedRoleMatrix() {
        assertPolicy("academic catalogue", setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY"), { role -> RoleAccessPolicy.canReadAcademicCatalogue(role) })
        assertPolicy("admissions read", setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN"), { role -> RoleAccessPolicy.canReadAdmissions(role) })
        assertPolicy("admissions write", setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR"), { role -> RoleAccessPolicy.canWriteAdmissions(role) })
        assertPolicy("enrollment read", setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN"), { role -> RoleAccessPolicy.canReadEnrollment(role) })
        assertPolicy("enrollment write", setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR"), { role -> RoleAccessPolicy.canWriteEnrollment(role) })
    }

    @Test
    fun schoolOfficeAndGovernanceRolesMatchTheExpectedRoleMatrix() {
        assertPolicy("finance office", setOf("ACCOUNTING", "SUPER_ADMIN", "CAMPUS_ADMIN"), { role -> RoleAccessPolicy.canUseFinanceOffice(role) })
        assertPolicy("faith formation", setOf("FFC", "SUPER_ADMIN", "CAMPUS_ADMIN"), { role -> RoleAccessPolicy.canReadFaithFormation(role) })
        assertPolicy("audit", setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "HR_OFFICER", "PRINCIPAL"), { role -> RoleAccessPolicy.canReadAudit(role) })
        assertPolicy("audit requires campus context", setOf("CAMPUS_ADMIN", "PRINCIPAL"), { role -> RoleAccessPolicy.auditRequiresCampus(role) })
        assertPolicy("network overview", setOf("SUPER_ADMIN", "HR_OFFICER"), { role -> RoleAccessPolicy.canReadNetworkOverview(role) })
    }

    @Test
    fun assignedElectionDutiesAreVisibleOnlyToAppointedSchoolRoles() {
        assertPolicy(
            "assigned election duties",
            setOf("PRINCIPAL", "DEAN", "FACULTY", "STUDENT", "PARENT", "HR_OFFICER"),
            { role -> RoleAccessPolicy.canReadAssignedElectionDuties(role) }
        )
    }

    @Test
    fun financeStatementReadsIncludeLearnerPortalRolesWithoutGrantingFinanceOffice() {
        assertEquals(setOf("ACCOUNTING", "SUPER_ADMIN", "CAMPUS_ADMIN"), RoleAccessPolicy.financeOfficeRoles)
        val statementReaders = RoleAccessPolicy.financeOfficeRoles + setOf("STUDENT", "PARENT")
        assertEquals(
            setOf("ACCOUNTING", "SUPER_ADMIN", "CAMPUS_ADMIN", "STUDENT", "PARENT"),
            statementReaders
        )
        assertFalse(RoleAccessPolicy.canUseFinanceOffice("STUDENT"))
        assertFalse(RoleAccessPolicy.canUseFinanceOffice("PARENT"))
    }

    @Test
    fun staffAttendanceScopesAreDistinctAndExplicit() {
        assertPolicy(
            "own staff attendance",
            setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY", "ACCOUNTING", "FFC", "HR_OFFICER"),
            { role -> RoleAccessPolicy.canReadStaffAttendanceWorkspace(role) }
        )
        assertPolicy(
            "campus daily staff attendance",
            setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN"),
            { role -> RoleAccessPolicy.canReadStaffAttendanceDay(role) }
        )
        assertPolicy(
            "staff attendance scanner",
            setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY"),
            { role -> RoleAccessPolicy.canScanStaffAttendance(role) }
        )
    }

    @Test
    fun studentParentFacultyAndTeacherWorkspacesAreIsolated() {
        assertPolicy("student portal", setOf("STUDENT"), { role -> RoleAccessPolicy.canUseStudentPortal(role) })
        assertPolicy("parent portal", setOf("PARENT"), { role -> RoleAccessPolicy.canUseParentPortal(role) })
        assertPolicy("class attendance marking", setOf("FACULTY"), { role -> RoleAccessPolicy.canMarkClassAttendance(role) })
        assertPolicy("student tasks", setOf("STUDENT"), { role -> RoleAccessPolicy.canReadStudentTasks(role) })
        assertPolicy(
            "teacher task management",
            setOf("FACULTY", "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN"),
            { role -> RoleAccessPolicy.canManageFacultyTasks(role) }
        )
    }

    @Test
    fun gradingReadAndWriteRolesAreDistinct() {
        assertPolicy(
            "gradebook read",
            setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "FACULTY", "PRINCIPAL", "DEAN"),
            { role -> RoleAccessPolicy.canReadGradebook(role) }
        )
        assertPolicy(
            "gradebook write",
            setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "FACULTY"),
            { role -> RoleAccessPolicy.canWriteGradebook(role) }
        )
    }

    @Test
    fun excuseLetterAndAttachmentRolesAreExplicit() {
        val reviewers = setOf("FACULTY", "REGISTRAR", "PRINCIPAL", "DEAN", "CAMPUS_ADMIN", "SUPER_ADMIN")
        assertPolicy("excuse review", reviewers, { role -> RoleAccessPolicy.canReviewExcuses(role) })
        assertPolicy("excuse summary", reviewers + "PARENT", { role -> RoleAccessPolicy.canReadExcuseSummary(role) })
        assertPolicy("excuse submission", setOf("PARENT", "SUPER_ADMIN"), { role -> RoleAccessPolicy.canSubmitExcuse(role) })
        assertPolicy("coursework attachment upload", setOf("STUDENT"), { role -> RoleAccessPolicy.canUploadTaskAttachment(role) })
    }

    @Test
    fun unknownAndNonCanonicalRolesAreDeniedExceptForExplicitFinanceNormalization() {
        val predicates = listOf<(String) -> Boolean>(
            { role -> RoleAccessPolicy.canReadAcademicCatalogue(role) },
            { role -> RoleAccessPolicy.canReadAdmissions(role) },
            { role -> RoleAccessPolicy.canWriteAdmissions(role) },
            { role -> RoleAccessPolicy.canReadEnrollment(role) },
            { role -> RoleAccessPolicy.canWriteEnrollment(role) },
            { role -> RoleAccessPolicy.canUseFinanceOffice(role) },
            { role -> RoleAccessPolicy.canReadFaithFormation(role) },
            { role -> RoleAccessPolicy.canReadAudit(role) },
            { role -> RoleAccessPolicy.auditRequiresCampus(role) },
            { role -> RoleAccessPolicy.canReadNetworkOverview(role) },
            { role -> RoleAccessPolicy.canReadStaffAttendanceWorkspace(role) },
            { role -> RoleAccessPolicy.canReadStaffAttendanceDay(role) },
            { role -> RoleAccessPolicy.canScanStaffAttendance(role) },
            { role -> RoleAccessPolicy.canUseStudentPortal(role) },
            { role -> RoleAccessPolicy.canUseParentPortal(role) },
            { role -> RoleAccessPolicy.canMarkClassAttendance(role) },
            { role -> RoleAccessPolicy.canReadStudentTasks(role) },
            { role -> RoleAccessPolicy.canManageFacultyTasks(role) },
            { role -> RoleAccessPolicy.canReadGradebook(role) },
            { role -> RoleAccessPolicy.canWriteGradebook(role) },
            { role -> RoleAccessPolicy.canReviewExcuses(role) },
            { role -> RoleAccessPolicy.canReadAssignedElectionDuties(role) },
            { role -> RoleAccessPolicy.canReadExcuseSummary(role) },
            { role -> RoleAccessPolicy.canSubmitExcuse(role) },
            { role -> RoleAccessPolicy.canUploadTaskAttachment(role) }
        )
        predicates.forEach { predicate ->
            assertFalse("unknown roles must be denied", predicate("UNKNOWN_ROLE"))
            assertFalse("whitespace/case variants must not silently grant access", predicate(" student "))
        }
        assertTrue(RoleAccessPolicy.canUseFinanceOffice(" accounting "))
    }

    private fun assertPolicy(
        name: String,
        allowedRoles: Set<String>,
        predicate: (String) -> Boolean
    ) {
        RoleAccessPolicy.qaRoles.forEach { role ->
            assertEquals("$name: unexpected result for $role", role in allowedRoles, predicate(role))
        }
    }
}
