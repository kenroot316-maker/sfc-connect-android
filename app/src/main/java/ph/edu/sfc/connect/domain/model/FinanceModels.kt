package ph.edu.sfc.connect.domain.model

data class FinanceOverview(val dayDate: String, val dayCollected: Double, val dayPaymentCount: Int, val monthLabel: String, val monthCollected: Double, val monthByMethod: Map<String, Double>, val receivables: Double, val pendingConfirmations: Int)
data class StudentFinanceStatement(val studentId: String, val studentName: String, val lrn: String?, val items: List<FinanceStatementItem>, val payments: List<FinanceStatementPayment>, val totalAssessed: Double, val totalPaidConfirmed: Double, val totalOutstanding: Double, val creditAdvance: Double)
data class FinanceStatementItem(val id: String, val academicYearCode: String, val name: String, val amount: Double, val paid: Double, val outstanding: Double)
data class FinanceStatementPayment(val orNumber: String, val amount: Double, val method: String, val status: String, val paidAt: String, val allocations: List<FinancePaymentAllocation>, val unallocated: Double)
data class FinancePaymentAllocation(val itemName: String, val amount: Double)
data class FinanceCollectionsReport(val date: String, val rows: List<FinanceCollectionRow>, val totalAmount: Double, val paymentCount: Int, val byMethod: Map<String, Double>)
data class FinanceCollectionRow(val orNumber: String, val paidAt: String, val studentName: String, val method: String, val amount: Double, val receivedByName: String?)
data class FinanceAgingReport(val asOf: String, val rows: List<FinanceAgingRow>, val receivables: Double, val bucketTotals: List<FinanceAgingBucket>)
data class FinanceAgingRow(val studentId: String, val studentName: String, val lrn: String?, val academicYearCode: String, val issuedOn: String, val daysOutstanding: Int, val bucket: String, val assessed: Double, val paid: Double, val balance: Double)
data class FinanceAgingBucket(val bucket: String, val amount: Double, val rows: Int)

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
data class FinancePaymentInput(val studentId: String, val assessmentId: String?, val amount: Double, val method: String, val reference: String?, val note: String?, val allowOverpayment: Boolean)
data class FinanceRecordedReceipt(val id: String, val studentId: String, val orNumber: String, val amount: Double, val method: String, val status: String, val paidAt: String, val allocations: List<FinanceReceiptAllocation>, val unallocated: Double)
