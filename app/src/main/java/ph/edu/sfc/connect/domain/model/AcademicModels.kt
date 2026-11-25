package ph.edu.sfc.connect.domain.model

data class AcademicYear(
    val id: String,
    val code: String,
    val startsAt: String,
    val endsAt: String,
    val isActive: Boolean,
    val terms: List<AcademicTerm>
)

data class AcademicTerm(
    val id: String,
    val code: String,
    val type: String,
    val startsAt: String,
    val endsAt: String,
    val containsToday: Boolean,
    val isActive: Boolean
)

data class AcademicSection(
    val id: String,
    val name: String,
    val gradeLevel: String,
    val levelType: String,
    val program: String?,
    val academicYearCode: String?,
    val adviserName: String?
)

data class AcademicSubject(
    val id: String,
    val code: String,
    val name: String,
    val levelType: String,
    val gradeLevel: String,
    val units: Double?
)

data class AcademicFacultyMember(
    val id: String,
    val name: String,
    val email: String
)

data class AcademicLoad(
    val id: String,
    val facultyName: String?,
    val sectionName: String?,
    val subjectCode: String?,
    val subjectName: String?,
    val schedule: List<AcademicScheduleEntry>
)

data class AcademicScheduleEntry(
    val day: String,
    val start: String,
    val end: String,
    val room: String?
)
