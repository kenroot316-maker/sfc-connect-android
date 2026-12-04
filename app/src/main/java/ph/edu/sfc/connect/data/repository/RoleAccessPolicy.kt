package ph.edu.sfc.connect.data.repository

/**
 * Client-side visibility and early-rejection policy mirrored from the API role allow-lists.
 *
 * This object is deliberately not an authorization boundary: I-LEARN JWT/RBAC and
 * tenant checks must still deny unauthorized requests. Keeping the mobile checks in
 * one place makes role drift visible to the exhaustive matrix tests.
 */
internal object RoleAccessPolicy {
    val qaRoles = listOf(
        "SUPER_ADMIN",
        "CAMPUS_ADMIN",
        "REGISTRAR",
        "PRINCIPAL",
        "DEAN",
        "FACULTY",
        "STUDENT",
        "PARENT",
        "ACCOUNTING",
        "FFC",
        "HR_OFFICER"
    )

    val financeOfficeRoles = setOf("ACCOUNTING", "SUPER_ADMIN", "CAMPUS_ADMIN")

    fun canReadAcademicCatalogue(role: String) =
        role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY")

    fun canReadAdmissions(role: String) =
        role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")

    fun canWriteAdmissions(role: String) =
        role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR")

    fun canReadEnrollment(role: String) =
        role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")

    fun canWriteEnrollment(role: String) =
        role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR")

    fun canUseFinanceOffice(role: String) =
        role.trim().uppercase() in financeOfficeRoles

    fun canReadFaithFormation(role: String) =
        role in setOf("FFC", "SUPER_ADMIN", "CAMPUS_ADMIN")

    fun canReadAudit(role: String) =
        role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "HR_OFFICER", "PRINCIPAL")

    fun auditRequiresCampus(role: String) =
        role in setOf("CAMPUS_ADMIN", "PRINCIPAL")

    fun canReadNetworkOverview(role: String) =
        role in setOf("SUPER_ADMIN", "HR_OFFICER")

    fun canReadStaffAttendanceWorkspace(role: String) =
        role in setOf(
            "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN",
            "FACULTY", "ACCOUNTING", "FFC", "HR_OFFICER"
        )

    fun canReadStaffAttendanceDay(role: String) =
        role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")

    fun canScanStaffAttendance(role: String) =
        role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY")

    fun canUseStudentPortal(role: String) = role == "STUDENT"

    fun canUseParentPortal(role: String) = role == "PARENT"

    fun canMarkClassAttendance(role: String) = role == "FACULTY"

    fun canReadStudentTasks(role: String) = role == "STUDENT"

    fun canManageFacultyTasks(role: String) =
        role in setOf("FACULTY", "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")

    fun canReadGradebook(role: String) =
        role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "FACULTY", "PRINCIPAL", "DEAN")

    fun canWriteGradebook(role: String) =
        role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "FACULTY")

    fun canReviewExcuses(role: String) =
        role in setOf("FACULTY", "REGISTRAR", "PRINCIPAL", "DEAN", "CAMPUS_ADMIN", "SUPER_ADMIN")

    fun canReadAssignedElectionDuties(role: String) =
        role in setOf("PRINCIPAL", "DEAN", "FACULTY", "STUDENT", "PARENT", "HR_OFFICER")

    fun canReadExcuseSummary(role: String) = canUseParentPortal(role) || canReviewExcuses(role)

    fun canSubmitExcuse(role: String) = canUseParentPortal(role) || role == "SUPER_ADMIN"

    fun canUploadTaskAttachment(role: String) = role == "STUDENT"
}
