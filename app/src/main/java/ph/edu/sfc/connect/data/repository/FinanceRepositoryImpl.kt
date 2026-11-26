package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.finance.*
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.FinanceRepository
import retrofit2.Response

/**
 * Read-only finance adapter. Access is role-gated locally for clear UX and
 * independently enforced by I-LEARN RBAC, tenant context, and statement rules.
 */
class FinanceRepositoryImpl(
    private val api: FinanceApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : FinanceRepository {
    private val financeRoles = setOf("ACCOUNTING", "SUPER_ADMIN", "CAMPUS_ADMIN")

    override suspend fun loadOverview(day: String?): Result<FinanceOverview> =
        financeRequest(financeOnly = true) { token, campus ->
            api.overview(token, campus, day).checked { dto ->
                FinanceOverview(
                    dayDate = dto.day.date,
                    dayCollected = dto.day.collected,
                    dayPaymentCount = dto.day.count,
                    monthLabel = dto.month.label,
                    monthCollected = dto.month.collected,
                    monthByMethod = dto.month.byMethod,
                    receivables = dto.receivables,
                    pendingConfirmations = dto.pendingConfirmations
                )
            }
        }

    override suspend fun loadStatement(studentId: String): Result<StudentFinanceStatement> {
        if (studentId.isBlank()) return Result.failure(FinanceFailure.InvalidResponse)
        return financeRequest(financeOnly = false) { token, campus ->
            api.studentStatement(token, campus, studentId).checked { dto ->
                StudentFinanceStatement(
                    studentId = dto.student.id,
                    studentName = listOf(dto.student.firstName, dto.student.lastName).filter(String::isNotBlank).joinToString(" "),
                    lrn = dto.student.lrn,
                    items = dto.items.map { item ->
                        FinanceStatementItem(item.assessmentItemId, item.academicYearCode, item.name,
                            item.amount, item.allocatedConfirmed, item.outstanding)
                    },
                    payments = dto.payments.map { payment ->
                        FinanceStatementPayment(payment.orNumber, payment.amount, payment.method,
                            payment.status, payment.paidAt,
                            payment.allocations.map { FinancePaymentAllocation(it.itemName, it.amount) },
                            payment.unallocated)
                    },
                    totalAssessed = dto.totals.totalAssessed,
                    totalPaidConfirmed = dto.totals.totalPaidConfirmed,
                    totalOutstanding = dto.totals.totalOutstanding,
                    creditAdvance = dto.totals.creditAdvance
                )
            }
        }
    }

    override suspend fun loadCollections(day: String?, orFrom: String?, orTo: String?): Result<FinanceCollectionsReport> =
        financeRequest(financeOnly = true) { token, campus ->
            api.collections(token, campus, day, orFrom, orTo).checked { dto ->
                FinanceCollectionsReport(
                    date = dto.date,
                    rows = dto.rows.map { FinanceCollectionRow(it.orNumber, it.paidAt, it.studentName,
                        it.method, it.amount, it.receivedByName) },
                    totalAmount = dto.totals.amount,
                    paymentCount = dto.totals.count,
                    byMethod = dto.totals.byMethod
                )
            }
        }

    override suspend fun loadAging(): Result<FinanceAgingReport> =
        financeRequest(financeOnly = true) { token, campus ->
            api.aging(token, campus).checked { dto ->
                FinanceAgingReport(
                    asOf = dto.asOf,
                    rows = dto.rows.map { FinanceAgingRow(it.studentId, it.studentName, it.lrn,
                        it.academicYearCode, it.issuedOn, it.daysOutstanding, it.bucket,
                        it.assessed, it.paid, it.balance) },
                    receivables = dto.totals.receivables,
                    bucketTotals = dto.totals.byBucket.map { FinanceAgingBucket(it.bucket, it.amount, it.rows) }
                )
            }
        }

    private suspend fun <T> financeRequest(
        financeOnly: Boolean,
        block: suspend (String, String) -> Result<T>
    ): Result<T> {
        val allowed = if (financeOnly) role in financeRoles else role in financeRoles + setOf("STUDENT", "PARENT")
        if (!allowed) return Result.failure(FinanceFailure.Forbidden)
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(FinanceFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(FinanceFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
        catch (_: IOException) { Result.failure(FinanceFailure.NetworkUnavailable) }
        catch (e: FinanceFailure) { Result.failure(e) }
        catch (_: Exception) { Result.failure(FinanceFailure.Unexpected) }
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            401 -> FinanceFailure.SessionExpired
            403 -> FinanceFailure.Forbidden
            404 -> FinanceFailure.NotFound
            429 -> FinanceFailure.TooManyRequests
            in 500..599 -> FinanceFailure.ServiceUnavailable
            else -> FinanceFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(FinanceFailure.InvalidResponse)
        return try { Result.success(map(body)) }
        catch (e: FinanceFailure) { Result.failure(e) }
        catch (_: Exception) { Result.failure(FinanceFailure.InvalidResponse) }
    }
}

sealed class FinanceFailure(message: String) : Exception(message) {
    data object CampusContextRequired : FinanceFailure("A campus account is required to view finance information.")
    data object SessionUnavailable : FinanceFailure("Your session is unavailable. Sign in again.")
    data object SessionExpired : FinanceFailure("Your session has expired. Sign in again.")
    data object Forbidden : FinanceFailure("This finance information is not available to your school role.")
    data object NotFound : FinanceFailure("The requested student finance record was not found.")
    data object TooManyRequests : FinanceFailure("Please wait before trying again.")
    data object ServiceUnavailable : FinanceFailure("The finance service is temporarily unavailable.")
    data object NetworkUnavailable : FinanceFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : FinanceFailure("The finance service returned an invalid response.")
    data object RequestRejected : FinanceFailure("The finance request could not be completed.")
    data object Unexpected : FinanceFailure("Something went wrong. Please try again.")
}
