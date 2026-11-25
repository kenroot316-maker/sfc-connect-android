package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.AcademicFacultyMember
import ph.edu.sfc.connect.domain.model.AcademicLoad
import ph.edu.sfc.connect.domain.model.AcademicSection
import ph.edu.sfc.connect.domain.model.AcademicSubject
import ph.edu.sfc.connect.domain.model.AcademicYear

/** Read-only academic catalogue. Server-side authorization remains mandatory. */
interface AcademicDataRepository {
    suspend fun academicYears(): Result<List<AcademicYear>>
    suspend fun sections(academicYearId: String? = null, levelType: String? = null, gradeLevel: String? = null): Result<List<AcademicSection>>
    suspend fun subjects(levelType: String? = null, gradeLevel: String? = null, search: String? = null): Result<List<AcademicSubject>>
    suspend fun faculty(): Result<List<AcademicFacultyMember>>
    suspend fun loads(termId: String? = null, sectionId: String? = null, facultyId: String? = null, levelType: String? = null, mine: Boolean? = null, today: Boolean? = null): Result<List<AcademicLoad>>
}
