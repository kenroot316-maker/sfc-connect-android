package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.finance.*
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.FinanceRepository
import retrofit2.Response

/** Authenticated finance adapter. Tenant isolation and mutation audits stay server-side. */
class FinanceRepositoryImpl(
    private val api: FinanceApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : FinanceRepository {
    override suspend fun loadOverview(day: String?): Result<FinanceOverview> =
        financeRequest(financeOnly = true) { token, campus ->
            api.overview(token, campus, day).checked { dto ->
                FinanceOverview(dto.day.date, dto.day.collected, dto.day.count, dto.month.label, dto.month.collected,
                    dto.month.byMethod, dto.receivables, dto.pendingConfirmations)
            }
        }

    override suspend fun loadStatement(studentId: String): Result<StudentFinanceStatement> {
        if (studentId.isBlank()) return Result.failure(FinanceFailure.InvalidInput)
        return financeRequest(financeOnly = false) { token, campus ->
            api.studentStatement(token, campus, studentId).checked { dto ->
                StudentFinanceStatement(
                    dto.student.id,
                    listOf(dto.student.firstName, dto.student.lastName).filter(String::isNotBlank).joinToString(" "),
                    dto.student.lrn,
                    dto.items.map { FinanceStatementItem(it.assessmentItemId, it.academicYearCode, it.name, it.amount, it.allocatedConfirmed, it.outstanding, it.assessmentId) },
                    dto.payments.map { p -> FinanceStatementPayment(p.orNumber, p.amount, p.method, p.status, p.paidAt, p.allocations.map { FinancePaymentAllocation(it.itemName, it.amount) }, p.unallocated) },
                    dto.totals.totalAssessed, dto.totals.totalPaidConfirmed, dto.totals.totalOutstanding, dto.totals.creditAdvance
                )
            }
        }
    }

    override suspend fun loadCollections(day: String?, orFrom: String?, orTo: String?): Result<FinanceCollectionsReport> =
        financeRequest(financeOnly = true) { token, campus ->
            api.collections(token, campus, day, orFrom, orTo).checked { dto ->
                FinanceCollectionsReport(dto.date, dto.rows.map { FinanceCollectionRow(it.orNumber, it.paidAt, it.studentName, it.method, it.amount, it.receivedByName, it.reference) },
                    dto.totals.amount, dto.totals.count, dto.totals.byMethod)
            }
        }

    override suspend fun loadAging(): Result<FinanceAgingReport> =
        financeRequest(financeOnly = true) { token, campus ->
            api.aging(token, campus).checked { dto ->
                FinanceAgingReport(dto.asOf, dto.rows.map { FinanceAgingRow(it.studentId, it.studentName, it.lrn, it.academicYearCode, it.issuedOn, it.daysOutstanding, it.bucket, it.assessed, it.paid, it.balance) },
                    dto.totals.receivables, dto.totals.byBucket.map { FinanceAgingBucket(it.bucket, it.amount, it.rows) })
            }
        }

    override suspend fun loadFinanceStudents(query: String?): Result<List<FinanceStudentOption>> =
        financeRequest(financeOnly = true) { token, campus ->
            api.financeStudents(token, campus, query?.trim()?.take(100)?.takeIf(String::isNotEmpty)).checked { rows ->
                rows.map { FinanceStudentOption(it.id, it.lrn, it.person.firstName, it.person.lastName) }
            }
        }

    override suspend fun loadFeeItems(activeOnly: Boolean?): Result<List<FinanceFeeItem>> =
        financeRequest(financeOnly = true) { token, campus ->
            api.feeItems(token, campus, activeOnly).checked { rows -> rows.map { it.toDomain() } }
        }

    override suspend fun saveFeeItem(id: String?, input: FinanceFeeItemInput): Result<FinanceFeeItem> {
        if (input.name.isBlank() || !input.amount.isFinite() || input.amount < 0.0 || input.amount > 10_000_000.0) {
            return Result.failure(FinanceFailure.InvalidInput)
        }
        val body = FinanceFeeItemWriteDto(input.name.trim(), input.amount, input.category, input.gradeLevel?.trim()?.takeIf(String::isNotEmpty), input.active)
        return financeRequest(financeOnly = true) { token, campus ->
            val response = if (id.isNullOrBlank()) api.createFeeItem(token, campus, body) else api.updateFeeItem(token, campus, id, body)
            response.checked { it.toDomain() }
        }
    }

    override suspend fun loadAcademicYears(): Result<FinanceAcademicYearCatalog> =
        financeRequest(financeOnly = true) { token, campus ->
            api.academicYears(token, campus).checked { dto ->
                FinanceAcademicYearCatalog(dto.activeYearId, dto.years.map { FinanceAcademicYear(it.id, it.code, it.isActive) })
            }
        }

    override suspend fun loadFinanceSections(academicYearId: String): Result<List<FinanceSectionOption>> {
        if (academicYearId.isBlank()) return Result.failure(FinanceFailure.InvalidInput)
        return financeRequest(financeOnly = true) { token, campus ->
            api.financeSections(token, campus, academicYearId).checked { rows ->
                rows.map { FinanceSectionOption(it.id, it.name, it.gradeLevel, it.levelType, it.enrolled) }
            }
        }
    }

    override suspend fun createAssessment(input: FinanceCreateAssessmentInput): Result<FinanceAssessmentCreated> {
        if (input.studentId.isBlank() || input.academicYearId.isBlank() || input.feeItemIds.isEmpty() ||
            input.feeItemIds.any(String::isBlank) || input.feeItemIds.distinct().size != input.feeItemIds.size) {
            return Result.failure(FinanceFailure.InvalidInput)
        }
        val body = FinanceCreateAssessmentWriteDto(input.studentId, input.feeItemIds, input.academicYearId)
        return financeRequest(financeOnly = true) { token, campus ->
            api.createAssessment(token, campus, body).checked { dto ->
                FinanceAssessmentCreated(dto.id, dto.academicYearId, dto.total, dto.items.size)
            }
        }
    }

    override suspend fun previewBulkAssessment(input: FinanceBulkAssessmentInput): Result<FinanceBulkAssessmentPreview> {
        if (!input.isValidBulkInput()) return Result.failure(FinanceFailure.InvalidInput)
        return financeRequest(financeOnly = true) { token, campus ->
            api.previewBulkAssessment(token, campus, input.scope, input.sectionId, input.gradeLevel, input.academicYearId).checked { dto ->
                FinanceBulkAssessmentPreview(dto.targets, dto.skipped)
            }
        }
    }

    override suspend fun createBulkAssessment(input: FinanceBulkAssessmentInput): Result<FinanceBulkAssessmentResult> {
        if (!input.isValidBulkInput()) return Result.failure(FinanceFailure.InvalidInput)
        val body = FinanceBulkAssessmentWriteDto(input.scope, input.sectionId, input.gradeLevel, input.academicYearId, input.feeItemIds)
        return financeRequest(financeOnly = true) { token, campus ->
            api.createBulkAssessments(token, campus, body).checked { dto ->
                FinanceBulkAssessmentResult(dto.created, dto.skipped)
            }
        }
    }

    private fun FinanceBulkAssessmentInput.isValidBulkInput(): Boolean =
        academicYearId.isNotBlank() && feeItemIds.isNotEmpty() && feeItemIds.none(String::isBlank) &&
            feeItemIds.distinct().size == feeItemIds.size &&
            when (scope) {
                "SECTION" -> !sectionId.isNullOrBlank() && gradeLevel.isNullOrBlank()
                "GRADE_LEVEL" -> !gradeLevel.isNullOrBlank() && sectionId.isNullOrBlank()
                else -> false
            }

    override suspend fun loadAssessments(studentId: String): Result<List<FinanceAssessmentOption>> {
        if (studentId.isBlank()) return Result.failure(FinanceFailure.InvalidInput)
        return financeRequest(financeOnly = true) { token, campus ->
            api.assessments(token, campus, studentId).checked { rows ->
                rows.map { a ->
                    val confirmed = a.payments.filter { it.status == "CONFIRMED" }.sumOf { it.amount }
                    FinanceAssessmentOption(a.id, a.studentId, a.academicYearCode, a.total, (a.total - confirmed).coerceAtLeast(0.0), a.items.map { it.name to it.amount })
                }
            }
        }
    }

    override suspend fun loadPayments(status: String?): Result<List<FinancePaymentRecord>> =
        financeRequest(financeOnly = true) { token, campus ->
            api.payments(token, campus, status?.takeIf { it != "ALL" }).checked { rows ->
                rows.map { p ->
                    val studentName = listOf(p.student.person.firstName, p.student.person.lastName).filter(String::isNotBlank).joinToString(" ")
                    FinancePaymentRecord(p.id, p.student.id, studentName, p.student.lrn, p.orNumber, p.amount, p.method, p.status,
                        p.reference, p.note, p.paidAt, p.receivedBy?.name, p.assessment?.academicYearId,
                        p.allocations.map { FinanceReceiptAllocation(it.itemName, it.amount) }, p.voidedByName, p.voidedAt, p.voidReason)
                }
            }
        }

    override suspend fun recordPayment(input: FinancePaymentInput): Result<FinanceRecordedReceipt> {
        if (input.studentId.isBlank() || !input.amount.isFinite() || input.amount <= 0.0 || input.amount > 10_000_000.0) {
            return Result.failure(FinanceFailure.InvalidInput)
        }
        val body = FinanceRecordPaymentWriteDto(input.studentId, input.assessmentId?.takeIf(String::isNotBlank), input.amount,
            input.method, input.reference?.trim()?.takeIf(String::isNotEmpty), input.note?.trim()?.takeIf(String::isNotEmpty), input.allowOverpayment,
            input.reissueOfId?.trim()?.takeIf(String::isNotEmpty))
        return financeRequest(financeOnly = true) { token, campus ->
            api.recordPayment(token, campus, body).checked { p ->
                FinanceRecordedReceipt(p.id, p.studentId, p.orNumber, p.amount, p.method, p.status, p.paidAt,
                    p.allocations.map { FinanceReceiptAllocation(it.itemName, it.amount) }, p.unallocated)
            }
        }
    }

    override suspend fun confirmPayment(paymentId: String): Result<Unit> {
        if (paymentId.isBlank()) return Result.failure(FinanceFailure.InvalidInput)
        return financeRequest(financeOnly = true) { token, campus -> api.confirmPayment(token, campus, paymentId).checked { Unit } }
    }

    override suspend fun initiatePortalDemoPayment(input: FinancePortalPaymentInput): Result<FinancePortalPayment> {
        if (!canUsePortalDemoPaymentRole(role)) return Result.failure(FinanceFailure.Forbidden)
        val method = input.method.trim().uppercase()
        if (input.assessmentId.isBlank() || !input.amount.isFinite() || input.amount <= 0.0 ||
            input.amount > 1_000_000.0 || method !in setOf("GCASH", "MAYA")) {
            return Result.failure(FinanceFailure.InvalidInput)
        }
        return financeRequest(financeOnly = false) { token, campus ->
            api.createPortalDemoPayment(token, campus, FinancePortalPaymentWriteDto(input.assessmentId, input.amount, method))
                .checked { dto -> dto.toDomain() }
        }
    }

    override suspend fun confirmPortalDemoPayment(paymentId: String): Result<FinancePortalPayment> {
        if (!canUsePortalDemoPaymentRole(role)) return Result.failure(FinanceFailure.Forbidden)
        if (paymentId.isBlank()) return Result.failure(FinanceFailure.InvalidInput)
        return financeRequest(financeOnly = false) { token, campus ->
            api.confirmPortalDemoPayment(token, campus, paymentId).checked { dto -> dto.toDomain() }
        }
    }

    override suspend fun refundPayment(paymentId: String, note: String): Result<Unit> {
        if (paymentId.isBlank() || note.isBlank()) return Result.failure(FinanceFailure.InvalidInput)
        return financeRequest(financeOnly = true) { token, campus -> api.refundPayment(token, campus, paymentId, FinanceNoteWriteDto(note.trim())).checked { Unit } }
    }

    override suspend fun voidPayment(paymentId: String, reason: String): Result<Unit> {
        if (paymentId.isBlank() || reason.isBlank()) return Result.failure(FinanceFailure.InvalidInput)
        return financeRequest(financeOnly = true) { token, campus -> api.voidPayment(token, campus, paymentId, FinanceReasonWriteDto(reason.trim())).checked { Unit } }
    }

    private fun FinancePortalPaymentDto.toDomain() =
        FinancePortalPayment(id, orNumber, amount, method, status, reference)

    private fun FinanceFeeItemDto.toDomain() = FinanceFeeItem(id, name, amount, category, gradeLevel, active)

    private suspend fun <T> financeRequest(financeOnly: Boolean, block: suspend (String, String) -> Result<T>): Result<T> {
        val allowed = if (financeOnly) canUseFinanceOfficeRole(role) else role.trim().uppercase() in FINANCE_ROLES + setOf("STUDENT", "PARENT")
        if (!allowed) return Result.failure(FinanceFailure.Forbidden)
        val campus = campusId?.takeIf(String::isNotBlank) ?: return Result.failure(FinanceFailure.CampusContextRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null } ?: return Result.failure(FinanceFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
        catch (_: IOException) { Result.failure(FinanceFailure.NetworkUnavailable) }
        catch (e: FinanceFailure) { Result.failure(e) }
        catch (_: Exception) { Result.failure(FinanceFailure.Unexpected) }
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            400, 409 -> FinanceFailure.RequestRejected
            401 -> FinanceFailure.SessionExpired
            403 -> FinanceFailure.Forbidden
            404 -> FinanceFailure.NotFound
            429 -> FinanceFailure.TooManyRequests
            in 500..599 -> FinanceFailure.ServiceUnavailable
            else -> FinanceFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(FinanceFailure.InvalidResponse)
        return try { Result.success(map(body)) } catch (_: Exception) { Result.failure(FinanceFailure.InvalidResponse) }
    }
}

internal fun canUseFinanceOfficeRole(role: String): Boolean = role.trim().uppercase() in FINANCE_ROLES
internal fun canUsePortalDemoPaymentRole(role: String): Boolean =
    role.trim().uppercase() in setOf("STUDENT", "PARENT")
private val FINANCE_ROLES = setOf("ACCOUNTING", "SUPER_ADMIN", "CAMPUS_ADMIN")

sealed class FinanceFailure(message: String) : Exception(message) {
    data object CampusContextRequired : FinanceFailure("A campus account is required to view finance information.")
    data object SessionUnavailable : FinanceFailure("Your session is unavailable. Sign in again.")
    data object SessionExpired : FinanceFailure("Your session has expired. Sign in again.")
    data object Forbidden : FinanceFailure("This finance information is not available to your school role.")
    data object NotFound : FinanceFailure("The requested student finance record was not found.")
    data object TooManyRequests : FinanceFailure("Please wait before trying again.")
    data object ServiceUnavailable : FinanceFailure("The finance service is temporarily unavailable.")
    data object NetworkUnavailable : FinanceFailure("Unable to connect. Check your internet connection.")
    data object InvalidInput : FinanceFailure("Check the finance details and try again.")
    data object InvalidResponse : FinanceFailure("The finance service returned an invalid response.")
    data object RequestRejected : FinanceFailure("The finance request was rejected. Refresh the record and review the server response.")
    data object Unexpected : FinanceFailure("Something went wrong. Please try again.")
}
