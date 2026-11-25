package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.academic.AcademicApi
import ph.edu.sfc.connect.data.remote.academic.AcademicFacultyDto
import ph.edu.sfc.connect.data.remote.academic.AcademicLoadDto
import ph.edu.sfc.connect.data.remote.academic.AcademicSectionDto
import ph.edu.sfc.connect.data.remote.academic.AcademicSubjectDto
import ph.edu.sfc.connect.data.remote.academic.AcademicYearDto
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.AcademicDataRepository
import retrofit2.Response

/**
 * Read-only adapter for the existing I-LEARN API. The role check is a
 * conservative UI/data-access guard, never a replacement for server RBAC.
 */
class AcademicRepositoryImpl(
    private val api: AcademicApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : AcademicDataRepository {

    private val canReadAcademicCatalogue = canReadAcademicCatalogueRole(role)

    override suspend fun academicYears(): Result<List<AcademicYear>> =
        request { bearer, campus ->
            api.academicYears(bearer, campus).checked { it.years.map(AcademicYearDto::toDomain) }
        }

    override suspend fun sections(academicYearId: String?, levelType: String?, gradeLevel: String?): Result<List<AcademicSection>> =
        request { bearer, campus ->
            api.sections(bearer, campus, academicYearId.clean(), levelType.clean(), gradeLevel.clean())
                .checked { rows -> rows.map(AcademicSectionDto::toDomain) }
        }

    override suspend fun subjects(levelType: String?, gradeLevel: String?, search: String?): Result<List<AcademicSubject>> =
        request { bearer, campus ->
            api.subjects(bearer, campus, levelType.clean(), gradeLevel.clean(), search.clean())
                .checked { rows -> rows.map(AcademicSubjectDto::toDomain) }
        }

    override suspend fun faculty(): Result<List<AcademicFacultyMember>> =
        request { bearer, campus ->
            api.faculty(bearer, campus).checked { rows -> rows.map(AcademicFacultyDto::toDomain) }
        }

    override suspend fun loads(termId: String?, sectionId: String?, facultyId: String?, levelType: String?, mine: Boolean?, today: Boolean?): Result<List<AcademicLoad>> =
        request { bearer, campus ->
            api.loads(bearer, campus, termId.clean(), sectionId.clean(), facultyId.clean(), levelType.clean(), mine, today)
                .checked { body -> body.loads.map(AcademicLoadDto::toDomain) }
        }

    private suspend fun <T> request(block: suspend (String, String) -> Result<T>): Result<T> {
        if (!canReadAcademicCatalogue) return Result.failure(AcademicFailure.Forbidden)
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(AcademicFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(AcademicFailure.SessionUnavailable)
        return try {
            block("Bearer $token", campus)
        } catch (_: IOException) {
            Result.failure(AcademicFailure.NetworkUnavailable)
        } catch (_: Exception) {
            Result.failure(AcademicFailure.Unexpected)
        }
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            401 -> AcademicFailure.SessionExpired
            403 -> AcademicFailure.Forbidden
            429 -> AcademicFailure.TooManyRequests
            in 500..599 -> AcademicFailure.ServiceUnavailable
            else -> AcademicFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(AcademicFailure.InvalidResponse)
        return Result.success(map(body))
    }
}

private fun String?.clean(): String? = this?.trim()?.takeIf(String::isNotEmpty)

private fun AcademicYearDto.toDomain() = AcademicYear(
    id = id, code = code, startsAt = startsAt, endsAt = endsAt,
    isActive = isActive, terms = terms.map {
        AcademicTerm(it.id, it.code, it.type, it.startsAt, it.endsAt, it.containsToday, it.active)
    }
)

private fun AcademicSectionDto.toDomain() = AcademicSection(
    id = id, name = name, gradeLevel = gradeLevel, levelType = levelType,
    program = program, academicYearCode = academicYear?.code, adviserName = adviser?.name
)

private fun AcademicSubjectDto.toDomain() = AcademicSubject(
    id = id, code = code, name = name, levelType = levelType,
    gradeLevel = gradeLevel, units = units
)

private fun AcademicFacultyDto.toDomain() = AcademicFacultyMember(id, name, email)

private fun AcademicLoadDto.toDomain() = AcademicLoad(
    id = id, facultyName = faculty?.name, sectionName = section?.name,
    subjectCode = subject?.code, subjectName = subject?.name,
    schedule = schedule.map { AcademicScheduleEntry(it.day, it.start, it.end, it.room) }
)

sealed class AcademicFailure(message: String) : Exception(message) {
    data object CampusContextRequired : AcademicFailure("A campus account is required for academic information.")
    data object SessionUnavailable : AcademicFailure("Your session is unavailable. Sign in again.")
    data object SessionExpired : AcademicFailure("Your session has expired. Sign in again.")
    data object Forbidden : AcademicFailure("Your account is not permitted to view this academic information.")
    data object TooManyRequests : AcademicFailure("Please wait before trying again.")
    data object ServiceUnavailable : AcademicFailure("The school service is temporarily unavailable.")
    data object NetworkUnavailable : AcademicFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : AcademicFailure("The school service returned an invalid response.")
    data object RequestRejected : AcademicFailure("The request could not be completed.")
    data object Unexpected : AcademicFailure("Something went wrong. Please try again.")
}

internal fun canReadAcademicCatalogueRole(role: String): Boolean = role in setOf(
    "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY"
)
