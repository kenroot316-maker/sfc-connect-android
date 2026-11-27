package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.student.*
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.StudentPortalRepository
import retrofit2.Response

/** Student-only adapter. Backend resolves the student from JWT subject; no student ID is accepted. */
class StudentPortalRepositoryImpl(
    private val api: StudentPortalApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : StudentPortalRepository {
    override suspend fun loadProfile(): Result<StudentPortalData> = request { token, campus ->
        api.profile(token, campus).checked { dto ->
            val s = dto.student ?: throw StudentPortalFailure.InvalidResponse
            StudentPortalData(s.firstName, s.lastName, s.lrn, s.campus?.name,
                s.enrollment?.section?.name, s.enrollment?.section?.gradeLevel,
                s.enrollment?.section?.levelType, s.enrollment?.academicYear?.code,
                studentId = s.id.takeIf(String::isNotBlank))
        }
    }

    override suspend fun loadSchedule(): Result<StudentScheduleData> = request { token, campus ->
        api.schedule(token, campus).checked { dto ->
            StudentScheduleData(dto.term?.code, dto.section?.name, dto.rows.map { row ->
                StudentScheduleClass(row.code, row.subject, row.facultyName, row.schedule.map {
                    StudentScheduleEntry(it.day, it.start, it.end, it.room)
                })
            })
        }
    }

    override suspend fun loadGrades(): Result<StudentGradesData> = request { token, campus ->
        api.grades(token, campus).checked { dto ->
            StudentGradesData(dto.terms.map { term ->
                StudentGradeTerm(term.id, term.code, term.type, term.academicYearCode,
                    term.subjects.map { StudentGradeSubject(it.code, it.name, it.units, it.final) }, term.gwa)
            })
        }
    }

    override suspend fun loadAttendance(): Result<StudentAttendanceData> = request { token, campus ->
        api.attendance(token, campus).checked { dto ->
            val s = dto.summary ?: throw StudentPortalFailure.InvalidResponse
            StudentAttendanceData(s.month, s.PRESENT, s.LATE, s.ABSENT, s.EXCUSED, s.total, s.rate,
                dto.recent.map { StudentAttendanceRecord(it.date, it.subjectName ?: it.subjectCode, it.status, it.note) })
        }
    }

    override suspend fun loadFinance(): Result<StudentFinanceData> = request { token, campus ->
        api.finance(token, campus).checked { dto ->
            StudentFinanceData(
                assessmentTotal = dto.assessmentTotal,
                paid = dto.paid,
                balance = dto.balance,
                assessments = dto.assessments.map { item ->
                    StudentFinanceAssessment(
                        id = item.id,
                        academicYearCode = item.academicYear?.code ?: "—",
                        total = item.total,
                        paid = item.paid,
                        balance = item.balance,
                        items = item.items.map { StudentFinanceItem(it.name, it.amount) }
                    )
                },
                payments = dto.payments.map {
                    StudentFinancePayment(it.orNumber, it.amount, it.method, it.status, it.reference, it.note, it.paidAt)
                }
            )
        }
    }

    private suspend fun <T> request(block: suspend (String, String) -> Result<T>): Result<T> {
        if (!RoleAccessPolicy.canUseStudentPortal(role)) return Result.failure(StudentPortalFailure.Forbidden)
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(StudentPortalFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(StudentPortalFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
        catch (_: IOException) { Result.failure(StudentPortalFailure.NetworkUnavailable) }
        catch (e: StudentPortalFailure) { Result.failure(e) }
        catch (_: Exception) { Result.failure(StudentPortalFailure.Unexpected) }
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            401 -> StudentPortalFailure.SessionExpired
            403 -> StudentPortalFailure.Forbidden
            404 -> StudentPortalFailure.NoLinkedStudent
            429 -> StudentPortalFailure.TooManyRequests
            in 500..599 -> StudentPortalFailure.ServiceUnavailable
            else -> StudentPortalFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(StudentPortalFailure.InvalidResponse)
        return try { Result.success(map(body)) } catch (e: StudentPortalFailure) { Result.failure(e) }
    }
}

sealed class StudentPortalFailure(message: String) : Exception(message) {
    data object CampusContextRequired : StudentPortalFailure("A campus account is required to view student information.")
    data object SessionUnavailable : StudentPortalFailure("Your session is unavailable. Sign in again.")
    data object SessionExpired : StudentPortalFailure("Your session has expired. Sign in again.")
    data object Forbidden : StudentPortalFailure("This information is available only to the signed-in student.")
    data object NoLinkedStudent : StudentPortalFailure("No student record is linked to this account.")
    data object TooManyRequests : StudentPortalFailure("Please wait before trying again.")
    data object ServiceUnavailable : StudentPortalFailure("The school service is temporarily unavailable.")
    data object NetworkUnavailable : StudentPortalFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : StudentPortalFailure("The school service returned an invalid response.")
    data object RequestRejected : StudentPortalFailure("The request could not be completed.")
    data object Unexpected : StudentPortalFailure("Something went wrong. Please try again.")
}
