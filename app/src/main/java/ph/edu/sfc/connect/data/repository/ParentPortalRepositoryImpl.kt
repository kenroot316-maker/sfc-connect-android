package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.parent.*
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.ParentPortalRepository
import retrofit2.Response

/** Parent adapter. Backend verifies every requested child against this guardian's link. */
class ParentPortalRepositoryImpl(
    private val api: ParentPortalApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : ParentPortalRepository {
    override suspend fun loadChildren(): Result<List<ParentChildSummary>> = request { token, campus ->
        api.children(token, campus).checked { dto -> dto.children.map { c ->
            ParentChildSummary(c.id, c.firstName, c.lastName, c.relationship, c.section, c.gradeLevel,
                c.levelType, c.academicYearCode, c.assessmentTotal, c.paid, c.balance, c.attendanceRate, c.gwa)
        } }
    }

    override suspend fun loadChild(childId: String): Result<ParentChildDetail> {
        if (childId.isBlank()) return Result.failure(ParentPortalFailure.InvalidResponse)
        return request { token, campus ->
            api.child(token, campus, childId).checked { dto ->
                val s = dto.student ?: throw ParentPortalFailure.InvalidResponse
                val a = dto.attendance ?: throw ParentPortalFailure.InvalidResponse
                val f = dto.finance ?: throw ParentPortalFailure.InvalidResponse
                val profile = StudentPortalData(s.firstName, s.lastName, s.lrn, s.campus?.name,
                    s.enrollment?.section?.name, s.enrollment?.section?.gradeLevel,
                    s.enrollment?.section?.levelType, s.enrollment?.academicYear?.code,
                    studentId = s.id.takeIf(String::isNotBlank))
                val grades = StudentGradesData((dto.grades?.terms ?: emptyList()).map { term ->
                    StudentGradeTerm(term.id, term.code, term.type, term.academicYearCode,
                        term.subjects.map { StudentGradeSubject(it.code, it.name, it.units, it.final) }, term.gwa)
                })
                val summary = a.summary ?: throw ParentPortalFailure.InvalidResponse
                val attendance = StudentAttendanceData(summary.month, summary.PRESENT, summary.LATE,
                    summary.ABSENT, summary.EXCUSED, summary.total, summary.rate,
                    a.recent.map { StudentAttendanceRecord(it.date, it.subjectName ?: it.subjectCode, it.status, it.note) })
                val finance = ParentFinanceData(f.assessmentTotal, f.paid, f.balance,
                    f.assessments.map { item ->
                        ParentAssessment(item.academicYear?.code, item.total, item.paid, item.balance,
                            item.items.map { ParentAssessmentItem(it.name, it.amount) }, id = item.id)
                    },
                    f.payments.map {
                        ParentPayment(it.orNumber, it.amount, it.method, it.status, it.paidAt, id = it.id, reference = it.reference)
                    })
                ParentChildDetail(profile, grades, attendance, finance)
            }
        }
    }

    override suspend fun initiatePayment(assessmentId: String, amount: Double, method: String): Result<ParentPayment> {
        if (assessmentId.isBlank() || !amount.isFinite() || amount <= 0.0 || amount > 1_000_000.0 ||
            method !in setOf("GCASH", "MAYA")) {
            return Result.failure(ParentPortalFailure.InvalidInput)
        }
        return request { token, campus ->
            api.initiatePayment(token, campus, ParentPortalPaymentWriteDto(assessmentId, amount, method))
                .checked { it.toDomain() }
        }
    }

    override suspend fun confirmPayment(paymentId: String): Result<ParentPayment> {
        if (paymentId.isBlank()) return Result.failure(ParentPortalFailure.InvalidInput)
        return request { token, campus ->
            api.confirmPayment(token, campus, paymentId).checked { it.toDomain() }
        }
    }

    private fun ParentPaymentDto.toDomain() = ParentPayment(
        orNumber = orNumber,
        amount = amount,
        method = method,
        status = status,
        paidAt = paidAt,
        id = id,
        reference = reference
    )

    private suspend fun <T> request(block: suspend (String, String) -> Result<T>): Result<T> {
        if (role != "PARENT") return Result.failure(ParentPortalFailure.Forbidden)
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(ParentPortalFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(ParentPortalFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
        catch (_: IOException) { Result.failure(ParentPortalFailure.NetworkUnavailable) }
        catch (e: ParentPortalFailure) { Result.failure(e) }
        catch (_: Exception) { Result.failure(ParentPortalFailure.Unexpected) }
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            401 -> ParentPortalFailure.SessionExpired
            403 -> ParentPortalFailure.Forbidden
            404 -> ParentPortalFailure.NoLinkedChild
            429 -> ParentPortalFailure.TooManyRequests
            in 500..599 -> ParentPortalFailure.ServiceUnavailable
            else -> ParentPortalFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(ParentPortalFailure.InvalidResponse)
        return try { Result.success(map(body)) } catch (e: ParentPortalFailure) { Result.failure(e) }
    }
}

sealed class ParentPortalFailure(message: String) : Exception(message) {
    data object CampusContextRequired : ParentPortalFailure("A campus account is required to view family information.")
    data object SessionUnavailable : ParentPortalFailure("Your session is unavailable. Sign in again.")
    data object InvalidInput : ParentPortalFailure("Check the assessment, amount and payment method.")
    data object SessionExpired : ParentPortalFailure("Your session has expired. Sign in again.")
    data object Forbidden : ParentPortalFailure("Family information is available only to the linked parent account.")
    data object NoLinkedChild : ParentPortalFailure("No linked child was found for this account.")
    data object TooManyRequests : ParentPortalFailure("Please wait before trying again.")
    data object ServiceUnavailable : ParentPortalFailure("The school service is temporarily unavailable.")
    data object NetworkUnavailable : ParentPortalFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : ParentPortalFailure("The school service returned an invalid response.")
    data object RequestRejected : ParentPortalFailure("The request could not be completed.")
    data object Unexpected : ParentPortalFailure("Something went wrong. Please try again.")
}
