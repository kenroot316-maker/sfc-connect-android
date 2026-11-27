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
        assertPolicy("academic catalogue", setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY"), RoleAccessPolicy::canReadAcademicCatalogue)
        assertPolicy("admissions read", setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN"), RoleAccessPolicy::canReadAdmissions)
        assertPolicy("admissions write", setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR"), RoleAccessPolicy::canWriteAdmissions)
        assertPolicy("enrollment read", setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN"), RoleAccessPolicy::canReadEnrollment)
        assertPolicy("enrollment write", setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR"), RoleAccessPolicy::canWriteEnrollment)
    }

    @Test
    fun schoolOfficeAndGovernanceRolesMatchTheExpectedRoleMatrix() {
        assertPolicy("finance office", setOf("ACCOUNTING", "SUPER_ADMIN", "CAMPUS_ADMIN"), RoleAccessPolicy::canUseFinanceOffice)
        assertPolicy("faith formation", setOf("FFC", "SUPER_ADMIN", "CAMPUS_ADMIN"), RoleAccessPolicy::canReadFaithFormation)
        assertPolicy("audit", setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "HR_OFFICER", "PRINCIPAL"), RoleAccessPolicy::canReadAudit)
        assertPolicy("audit requires campus context", setOf("CAMPUS_ADMIN", "PRINCIPAL"), RoleAccessPolicy::auditRequiresCampus)
        assertPolicy("network overview", setOf("SUPER_ADMIN", "HR_OFFICER"), RoleAccessPolicy::canReadNetworkOverview)
    }

    @Test
    fun staffAttendanceScopesAreDistinctAndExplicit() {
        assertPolicy(
            "own staff attendance",
            setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY", "ACCOUNTING", "FFC", "HR_OFFICER"),
            RoleAccessPolicy::canReadStaffAttendanceWorkspace
        )
        assertPolicy(
            "campus daily staff attendance",
            setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN"),
            RoleAccessPolicy::canReadStaffAttendanceDay
        )
        assertPolicy(
            "staff attendance scanner",
            setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY"),
            RoleAccessPolicy::canScanStaffAttendance
        )
    }

    @Test
    fun studentParentFacultyAndTeacherWorkspacesAreIsolated() {
        assertPolicy("student portal", setOf("STUDENT"), RoleAccessPolicy::canUseStudentPortal)
        assertPolicy("parent portal", setOf("PARENT"), RoleAccessPolicy::canUseParentPortal)
        assertPolicy("class attendance marking", setOf("FACULTY"), RoleAccessPolicy::canMarkClassAttendance)
        assertPolicy("student tasks", setOf("STUDENT"), RoleAccessPolicy::canReadStudentTasks)
        assertPolicy(
            "teacher task management",
            setOf("FACULTY", "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN"),
            RoleAccessPolicy::canManageFacultyTasks
        )
    }

    @Test
    fun gradingReadAndWriteRolesAreDistinct() {
        assertPolicy(
            "gradebook read",
            setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "FACULTY", "PRINCIPAL", "DEAN"),
            RoleAccessPolicy::canReadGradebook
        )
        assertPolicy(
            "gradebook write",
            setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "FACULTY"),
            RoleAccessPolicy::canWriteGradebook
        )
    }

    @Test
    fun excuseLetterAndAttachmentRolesAreExplicit() {
        val reviewers = setOf("FACULTY", "REGISTRAR", "PRINCIPAL", "DEAN", "CAMPUS_ADMIN", "SUPER_ADMIN")
        assertPolicy("excuse review", reviewers, RoleAccessPolicy::canReviewExcuses)
        assertPolicy("excuse summary", reviewers + "PARENT", RoleAccessPolicy::canReadExcuseSummary)
        assertPolicy("excuse submission", setOf("PARENT", "SUPER_ADMIN"), RoleAccessPolicy::canSubmitExcuse)
        assertPolicy("coursework attachment upload", setOf("STUDENT"), RoleAccessPolicy::canUploadTaskAttachment)
    }

    @Test
    fun unknownAndNonCanonicalRolesAreDeniedExceptForExplicitFinanceNormalization() {
        val predicates = listOf<(String) -> Boolean>(
            RoleAccessPolicy::canReadAcademicCatalogue,
            RoleAccessPolicy::canReadAdmissions,
            RoleAccessPolicy::canWriteAdmissions,
            RoleAccessPolicy::canReadEnrollment,
            RoleAccessPolicy::canWriteEnrollment,
            RoleAccessPolicy::canUseFinanceOffice,
            RoleAccessPolicy::canReadFaithFormation,
            RoleAccessPolicy::canReadAudit,
            RoleAccessPolicy::auditRequiresCampus,
            RoleAccessPolicy::canReadNetworkOverview,
            RoleAccessPolicy::canReadStaffAttendanceWorkspace,
            RoleAccessPolicy::canReadStaffAttendanceDay,
            RoleAccessPolicy::canScanStaffAttendance,
            RoleAccessPolicy::canUseStudentPortal,
            RoleAccessPolicy::canUseParentPortal,
            RoleAccessPolicy::canMarkClassAttendance,
            RoleAccessPolicy::canReadStudentTasks,
            RoleAccessPolicy::canManageFacultyTasks,
            RoleAccessPolicy::canReadGradebook,
            RoleAccessPolicy::canWriteGradebook,
            RoleAccessPolicy::canReviewExcuses,
            RoleAccessPolicy::canReadExcuseSummary,
            RoleAccessPolicy::canSubmitExcuse,
            RoleAccessPolicy::canUploadTaskAttachment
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
