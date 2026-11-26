package ph.edu.sfc.connect.ui.home

import ph.edu.sfc.connect.domain.repository.AcademicDataRepository
import ph.edu.sfc.connect.domain.repository.AdmissionAdminRepository
import ph.edu.sfc.connect.domain.repository.ElectionAdminRepository
import ph.edu.sfc.connect.domain.repository.ElectionsRepository
import ph.edu.sfc.connect.domain.repository.ParentPortalRepository
import ph.edu.sfc.connect.domain.repository.SchoolDataRepository
import ph.edu.sfc.connect.domain.repository.StudentPortalRepository
import ph.edu.sfc.connect.domain.repository.TasksRepository
import ph.edu.sfc.connect.domain.repository.AttendanceRepository
import ph.edu.sfc.connect.domain.repository.StaffAttendanceRepository
import ph.edu.sfc.connect.domain.repository.GradingRepository
import ph.edu.sfc.connect.domain.repository.ExcusesRepository
import ph.edu.sfc.connect.domain.repository.MediaRepository
import ph.edu.sfc.connect.domain.repository.FinanceRepository
import ph.edu.sfc.connect.domain.repository.FaithFormationRepository
import ph.edu.sfc.connect.domain.repository.AuditRepository
import ph.edu.sfc.connect.domain.repository.NetworkRepository
import ph.edu.sfc.connect.domain.repository.EnrollmentRepository

/**
 * Authenticated, role-scoped adapters created from the selected QA or Live API session.
 * Each repository still sends the bearer token and campus context to I-LEARN;
 * server-side RBAC and tenant checks remain authoritative.
 */
data class RoleWorkspaceRepositories(
    val communication: SchoolDataRepository? = null,
    val academic: AcademicDataRepository? = null,
    val student: StudentPortalRepository? = null,
    val parent: ParentPortalRepository? = null,
    val elections: ElectionsRepository? = null,
    val electionAdmin: ElectionAdminRepository? = null,
    val admissionsAdmin: AdmissionAdminRepository? = null,
    val tasks: TasksRepository? = null,
    val attendance: AttendanceRepository? = null,
    val staffAttendance: StaffAttendanceRepository? = null,
    val grading: GradingRepository? = null,
    val excuses: ExcusesRepository? = null,
    val media: MediaRepository? = null,
    val finance: FinanceRepository? = null,
    val faith: FaithFormationRepository? = null,
    val audit: AuditRepository? = null,
    val network: NetworkRepository? = null,
    val enrollment: EnrollmentRepository? = null
)
