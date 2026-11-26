package ph.edu.sfc.connect.data.repository

import java.io.IOException
import kotlinx.coroutines.CancellationException
import ph.edu.sfc.connect.data.remote.enrollment.*
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.EnrollmentRepository
import retrofit2.Response

class EnrollmentRepositoryImpl(
    private val api: EnrollmentApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : EnrollmentRepository {
    private val allowed = canReadEnrollmentRole(role)
    private val gson = Gson()

    override suspend fun directory(query: String?, levelType: String?, gradeLevel: String?, status: String?) =
        request { bearer, campus ->
            api.directory(bearer, campus, query.clean(), levelType.clean(), gradeLevel.clean(), status.clean())
                .checked { rows -> rows.map { it.toDomain() } }
        }

    override suspend fun enrollments(query: String?, levelType: String?, status: String?, academicYearId: String?) =
        request { bearer, campus ->
            api.enrollments(bearer, campus, academicYearId = academicYearId.clean(), levelType = levelType.clean(), status = status.clean(), query = query.clean())
                .checked { rows -> rows.map { it.toDomain() } }
        }

    override suspend fun candidates(query: String?, academicYearId: String?) = request { bearer, campus ->
        api.candidates(bearer, campus, academicYearId = academicYearId.clean(), query = query.clean()).checked { result ->
            result.candidates.map { EnrollmentCandidate(it.id, it.lrn, listOfNotNull(it.lastName, it.firstName, it.middleName).joinToString(", "), it.sex) }
        }
    }

    override suspend fun createEnrollment(studentId: String, sectionId: String) = writeRequest { bearer, campus ->
        if (studentId.isBlank() || sectionId.isBlank()) return@writeRequest Result.failure(EnrollmentFailure.InvalidRequest)
        api.createEnrollment(bearer, campus, CreateEnrollmentRequestDto(studentId, sectionId)).checked { it.toDomain() }
    }

    override suspend fun batchEnroll(studentIds: List<String>, sectionId: String) = writeRequest { bearer, campus ->
        val ids = studentIds.map(String::trim).filter(String::isNotEmpty).distinct()
        if (ids.isEmpty() || sectionId.isBlank()) return@writeRequest Result.failure(EnrollmentFailure.InvalidRequest)
        api.batchEnroll(bearer, campus, BatchEnrollmentRequestDto(ids, sectionId)).checked { response ->
            BatchEnrollmentResult(
                sectionName = response.section.name,
                createdCount = response.created.size,
                skipped = response.skipped.map { "${it.studentId}: ${it.reason}" }
            )
        }
    }

    override suspend fun updateEnrollment(enrollmentId: String, status: String?, sectionId: String?, note: String?) = writeRequest { bearer, campus ->
        if (enrollmentId.isBlank() || (status.isNullOrBlank() && sectionId.isNullOrBlank())) return@writeRequest Result.failure(EnrollmentFailure.InvalidRequest)
        api.updateEnrollment(bearer, campus, enrollmentId, UpdateEnrollmentRequestDto(status?.takeIf(String::isNotBlank), sectionId?.takeIf(String::isNotBlank), note?.take(280))).checked { it.toDomain() }
    }

    override suspend fun profile(studentId: String) = request { bearer, campus ->
        if (studentId.isBlank()) return@request Result.failure(EnrollmentFailure.InvalidRequest)
        api.profile(bearer, campus, studentId).checked { it.toDomain() }
    }

    override suspend fun sf1(sectionId: String) = request { bearer, campus ->
        if (sectionId.isBlank()) return@request Result.failure(EnrollmentFailure.InvalidRequest)
        api.sf1(bearer, campus, sectionId).checked { it.toDomain() }
    }

    override suspend fun sf1Csv(sectionId: String): Result<String> = request { bearer, campus ->
        if (sectionId.isBlank()) return@request Result.failure(EnrollmentFailure.InvalidRequest)
        api.sf1Csv(bearer, campus, sectionId).checked { body -> body.string() }
    }

    private suspend fun <T> request(block: suspend (String, String) -> Result<T>): Result<T> {
        if (!allowed) return Result.failure(EnrollmentFailure.Forbidden)
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(EnrollmentFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(EnrollmentFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: IOException) { Result.failure(EnrollmentFailure.NetworkUnavailable) }
        catch (_: Exception) { Result.failure(EnrollmentFailure.Unexpected) }
    }

    private suspend fun <T> writeRequest(block: suspend (String, String) -> Result<T>): Result<T> {
        if (!canWriteEnrollmentRole(role)) return Result.failure(EnrollmentFailure.Forbidden)
        val campus = campusId?.takeIf(String::isNotBlank) ?: return Result.failure(EnrollmentFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null } ?: return Result.failure(EnrollmentFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: IOException) { Result.failure(EnrollmentFailure.NetworkUnavailable) }
        catch (_: Exception) { Result.failure(EnrollmentFailure.Unexpected) }
    }

    private fun <T,R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when(code()) {
            401 -> EnrollmentFailure.SessionExpired
            403 -> EnrollmentFailure.Forbidden
            404 -> EnrollmentFailure.NotFound
            409 -> EnrollmentFailure.Conflict
            429 -> EnrollmentFailure.TooManyRequests
            in 500..599 -> EnrollmentFailure.ServiceUnavailable
            else -> EnrollmentFailure.RequestRejected
        })
        val value = body() ?: return Result.failure(EnrollmentFailure.InvalidResponse)
        return Result.success(map(value))
    }

    private fun EnrollmentDirectoryRowDto.toDomain() = LearnerDirectoryItem(
        id, lrn, status, firstName, lastName, middleName, sex, enrollmentId,
        enrollmentStatus, levelType, gradeLevel, sectionName, program, academicYearCode
    )
    private fun EnrollmentRecordDto.toDomain() = EnrollmentRecord(
        id, status, student.id, student.name, student.lrn, section.id,
        section.name, section.gradeLevel, section.levelType, academicYear.code
    )
    private fun LearnerProfileDto.toDomain() = LearnerProfile(
        id = student.id, lrn = student.lrn, status = student.status,
        displayName = listOfNotNull(student.firstName, student.middleName, student.lastName).joinToString(" "),
        sex = student.sex, birthDate = student.birthDate, email = student.email,
        phone = student.phone, address = student.address, campusName = student.campus?.name,
        current = current?.let { "${it.levelType} • ${it.gradeLevel} • ${it.sectionName} • ${it.academicYearCode}" },
        guardians = guardians.map { LearnerGuardian(it.name, it.relationship, it.phone, it.email, it.occupation) },
        history = enrollments.map { LearnerHistory(it.academicYear.code, it.section.name, "${it.section.levelType} • ${it.section.gradeLevel}", it.status, it.section.adviserName) },
        attendance = attendance.attendanceSummary(), grades = grades.gradesSummary(), finance = finance.financeSummary()
    )
    private fun Sf1ReportDto.toDomain() = Sf1Report(
        school.name, section.name, section.gradeLevel, section.levelType,
        section.adviserName, academicYear.code, section.capacity,
        rows.map { Sf1LearnerRow(it.no, it.lrn, it.name, it.sex, it.birthDate, it.age, it.address, it.guardian, it.guardianRelationship, it.guardianContact) },
        summary.male, summary.female, summary.total
    )
}

internal fun canWriteEnrollmentRole(role: String): Boolean = role in setOf(
    "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR"
)

internal fun canReadEnrollmentRole(role: String): Boolean = role in setOf(
    "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN"
)

private fun String?.clean(): String? = this?.trim()?.takeIf(String::isNotEmpty)

sealed class EnrollmentFailure(message: String) : Exception(message) {
    data object CampusContextRequired : EnrollmentFailure("A campus account is required for the registrar workspace.")
    data object SessionUnavailable : EnrollmentFailure("Your session is unavailable. Sign in again.")
    data object SessionExpired : EnrollmentFailure("Your session has expired. Sign in again.")
    data object Forbidden : EnrollmentFailure("Your account is not permitted to view registrar records.")
    data object NotFound : EnrollmentFailure("The requested learner or record was not found.")
    data object Conflict : EnrollmentFailure("The request conflicts with the current enrollment record.")
    data object TooManyRequests : EnrollmentFailure("Please wait before trying again.")
    data object ServiceUnavailable : EnrollmentFailure("The enrollment service is temporarily unavailable.")
    data object NetworkUnavailable : EnrollmentFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : EnrollmentFailure("The enrollment service returned an invalid response.")
    data object RequestRejected : EnrollmentFailure("The enrollment request was rejected.")
    data object InvalidRequest : EnrollmentFailure("A valid learner or section is required.")
    data object Unexpected : EnrollmentFailure("Unable to load registrar records right now.")
}

private fun com.google.gson.JsonObject?.attendanceSummary(): String? {
    val summary = this?.getAsJsonObject("summary") ?: return null
    fun value(key: String): String = summary.get(key)?.takeUnless { it.isJsonNull }?.asString ?: "0"
    val rate = summary.get("rate")?.takeUnless { it.isJsonNull }?.asString
    return buildString {
        append("Month: ").append(value("month"))
        append(" • Present: ").append(value("PRESENT"))
        append(" • Late: ").append(value("LATE"))
        append(" • Absent: ").append(value("ABSENT"))
        append(" • Excused: ").append(value("EXCUSED"))
        append(" • Records: ").append(value("total"))
        if (!rate.isNullOrBlank()) append(" • Present rate: ").append(rate).append("%")
    }
}

private fun com.google.gson.JsonObject?.gradesSummary(): String? {
    val terms = this?.getAsJsonArray("terms") ?: return null
    if (terms.size() == 0) return "No grades have been recorded."
    val latest = terms.last().asJsonObject
    val subjects = latest.getAsJsonArray("subjects")
    val gwa = latest.get("gwa")?.takeUnless { it.isJsonNull }?.asString
    return buildString {
        append("Latest term: ").append(latest.get("code")?.asString ?: "—")
        append(" • Subjects: ").append(subjects?.size() ?: 0)
        if (!gwa.isNullOrBlank()) append(" • GWA: ").append(gwa)
        append(" • Terms recorded: ").append(terms.size())
    }
}

private fun com.google.gson.JsonObject?.financeSummary(): String? {
    val data = this ?: return null
    fun amount(key: String): String = data.get(key)?.takeUnless { it.isJsonNull }?.asString ?: "0.00"
    val assessments = data.getAsJsonArray("assessments")?.size() ?: 0
    val payments = data.getAsJsonArray("payments")?.size() ?: 0
    return "Assessed: ₱${amount("assessmentTotal")} • Paid: ₱${amount("paid")} • Balance: ₱${amount("balance")} • Assessments: $assessments • Payments: $payments"
}
