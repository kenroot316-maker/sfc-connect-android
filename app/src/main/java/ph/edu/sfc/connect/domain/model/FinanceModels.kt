package ph.edu.sfc.connect.domain.model

import kotlin.math.roundToLong

data class FinanceOverview(val dayDate: String, val dayCollected: Double, val dayPaymentCount: Int, val monthLabel: String, val monthCollected: Double, val monthByMethod: Map<String, Double>, val receivables: Double, val pendingConfirmations: Int)
data class StudentFinanceStatement(val studentId: String, val studentName: String, val lrn: String?, val items: List<FinanceStatementItem>, val payments: List<FinanceStatementPayment>, val totalAssessed: Double, val totalPaidConfirmed: Double, val totalOutstanding: Double, val creditAdvance: Double)
data class FinanceStatementItem(
    val id: String,
    val academicYearCode: String,
    val name: String,
    val amount: Double,
    val paid: Double,
    val outstanding: Double,
    val assessmentId: String = ""
)

data class FinancePortalPaymentInput(val assessmentId: String, val amount: Double, val method: String)
data class FinancePortalPayment(
    val id: String,
    val orNumber: String,
    val amount: Double,
    val method: String,
    val status: String,
    val reference: String? = null
)
data class FinancePortalPaymentTarget(val assessmentId: String, val label: String, val balance: Double)

/** Groups statement lines by assessment; settled or unlinked lines never get a Pay action. */
fun financePortalPaymentTargets(items: List<FinanceStatementItem>): List<FinancePortalPaymentTarget> =
    items.filter { it.assessmentId.isNotBlank() }
        .groupBy { it.assessmentId }
        .mapNotNull { (assessmentId, lines) ->
            val balance = (lines.sumOf { it.outstanding.coerceAtLeast(0.0) } * 100.0).roundToLong() / 100.0
            if (balance <= 0.005) null
            else FinancePortalPaymentTarget(
                assessmentId = assessmentId,
                label = lines.firstOrNull()?.academicYearCode?.takeIf(String::isNotBlank)?.let { "SY " + it } ?: "School fees",
                balance = balance
            )
        }
data class FinanceStatementPayment(val orNumber: String, val amount: Double, val method: String, val status: String, val paidAt: String, val allocations: List<FinancePaymentAllocation>, val unallocated: Double)
data class FinancePaymentAllocation(val itemName: String, val amount: Double)
data class FinanceCollectionsReport(val date: String, val rows: List<FinanceCollectionRow>, val totalAmount: Double, val paymentCount: Int, val byMethod: Map<String, Double>)
data class FinanceCollectionRow(val orNumber: String, val paidAt: String, val studentName: String, val method: String, val amount: Double, val receivedByName: String?, val reference: String? = null)
data class FinanceAgingReport(val asOf: String, val rows: List<FinanceAgingRow>, val receivables: Double, val bucketTotals: List<FinanceAgingBucket>)
data class FinanceAgingRow(val studentId: String, val studentName: String, val lrn: String?, val academicYearCode: String, val issuedOn: String, val daysOutstanding: Int, val bucket: String, val assessed: Double, val paid: Double, val balance: Double)
data class FinanceAgingBucket(val bucket: String, val amount: Double, val rows: Int)

/* Finance assessment-generation models */
data class FinanceAcademicYear(val id: String, val code: String, val isActive: Boolean)
data class FinanceAcademicYearCatalog(val activeYearId: String?, val years: List<FinanceAcademicYear>)
data class FinanceSectionOption(val id: String, val name: String, val gradeLevel: String?, val levelType: String?, val enrolled: Int)
data class FinanceAssessmentCreated(val id: String, val academicYearId: String, val total: Double, val itemCount: Int)
data class FinanceBulkAssessmentPreview(val targets: Int, val skipped: Int)
data class FinanceBulkAssessmentResult(val created: Int, val skipped: Int)
data class FinanceCreateAssessmentInput(val studentId: String, val feeItemIds: List<String>, val academicYearId: String, val academicYearCode: String)
data class FinanceBulkAssessmentInput(val scope: String, val sectionId: String?, val gradeLevel: String?, val academicYearId: String, val academicYearCode: String, val feeItemIds: List<String>)

const val FINANCE_BULK_ASSESSMENT_MAX_TARGETS = 500
fun isFinanceBulkTargetCountAllowed(targetCount: Int): Boolean = targetCount in 1..FINANCE_BULK_ASSESSMENT_MAX_TARGETS

/**
 * The current single-assessment API always selects the latest-starting academic year.
 * Until the API accepts an explicit year, reject any different year before a POST.
 */
fun isSingleAssessmentYearSupported(selectedYearId: String, latestStartingYearId: String?): Boolean =
    selectedYearId.isNotBlank() && !latestStartingYearId.isNullOrBlank() && selectedYearId == latestStartingYearId

/* Finance Office workspace models */
data class FinanceStudentOption(val id: String, val lrn: String?, val firstName: String, val lastName: String) {
    val displayName: String get() = listOf(lastName, firstName).filter(String::isNotBlank).joinToString(", ")
}
data class FinanceFeeItem(val id: String, val name: String, val amount: Double, val category: String, val gradeLevel: String?, val active: Boolean)
data class FinanceFeeItemInput(val name: String, val amount: Double, val category: String, val gradeLevel: String?, val active: Boolean)
data class FinanceAssessmentOption(val id: String, val studentId: String, val academicYearCode: String?, val total: Double, val outstanding: Double, val items: List<Pair<String, Double>>)
data class FinanceReceiptAllocation(val itemName: String, val amount: Double)
data class FinancePaymentRecord(
    val id: String, val studentId: String, val studentName: String, val lrn: String?, val orNumber: String,
    val amount: Double, val method: String, val status: String, val reference: String?, val note: String?,
    val paidAt: String, val receivedByName: String?, val assessmentLabel: String?,
    val allocations: List<FinanceReceiptAllocation>, val voidedByName: String?, val voidedAt: String?, val voidReason: String?
)
data class FinancePaymentInput(val studentId: String, val assessmentId: String?, val amount: Double, val method: String, val reference: String?, val note: String?, val allowOverpayment: Boolean, val reissueOfId: String? = null)
data class FinanceRecordedReceipt(val id: String, val studentId: String, val orNumber: String, val amount: Double, val method: String, val status: String, val paidAt: String, val allocations: List<FinanceReceiptAllocation>, val unallocated: Double)
