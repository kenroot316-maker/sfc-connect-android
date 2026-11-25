package ph.edu.sfc.connect.data.remote.academic

data class AcademicYearsDto(
    val activeYearId: String? = null,
    val years: List<AcademicYearDto> = emptyList()
)

data class AcademicYearDto(
    val id: String = "",
    val code: String = "",
    val startsAt: String = "",
    val endsAt: String = "",
    val isActive: Boolean = false,
    val sections: Int = 0,
    val enrollments: Int = 0,
    val terms: List<AcademicTermDto> = emptyList()
)

data class AcademicTermDto(
    val id: String = "",
    val code: String = "",
    val type: String = "",
    val startsAt: String = "",
    val endsAt: String = "",
    val containsToday: Boolean = false,
    val active: Boolean = false
)

data class AcademicSectionDto(
    val id: String = "",
    val name: String = "",
    val gradeLevel: String = "",
    val levelType: String = "",
    val program: String? = null,
    val capacity: Int = 0,
    val adviser: AcademicPersonDto? = null,
    val academicYear: AcademicYearSummaryDto? = null,
    val enrolled: Int = 0,
    val loads: Int = 0,
    val enrollments: Int = 0
)

data class AcademicYearSummaryDto(
    val id: String = "",
    val code: String = ""
)

data class AcademicSubjectDto(
    val id: String = "",
    val code: String = "",
    val name: String = "",
    val levelType: String = "",
    val gradeLevel: String = "",
    val units: Double? = null,
    val loads: Int = 0
)

data class AcademicFacultyDto(
    val id: String = "",
    val name: String = "",
    val email: String = ""
)

data class AcademicPersonDto(
    val id: String = "",
    val name: String = ""
)

data class AcademicLoadsDto(
    val today: String = "",
    val activeTermId: String? = null,
    val terms: List<AcademicTermDto> = emptyList(),
    val loads: List<AcademicLoadDto> = emptyList()
)

data class AcademicLoadDto(
    val id: String = "",
    val schedule: List<AcademicScheduleEntryDto> = emptyList(),
    val today: List<String> = emptyList(),
    val faculty: AcademicPersonDto? = null,
    val section: AcademicLoadSectionDto? = null,
    val subject: AcademicLoadSubjectDto? = null,
    val term: AcademicTermDto? = null,
    val enrolled: Int = 0
)

data class AcademicScheduleEntryDto(
    val day: String = "",
    val start: String = "",
    val end: String = "",
    val room: String? = null
)

data class AcademicLoadSectionDto(
    val id: String = "",
    val name: String = "",
    val gradeLevel: String = "",
    val levelType: String = "",
    val program: String? = null,
    val capacity: Int = 0,
    val adviser: AcademicPersonDto? = null
)

data class AcademicLoadSubjectDto(
    val id: String = "",
    val code: String = "",
    val name: String = "",
    val units: Double? = null,
    val levelType: String = "",
    val gradeLevel: String = ""
)
