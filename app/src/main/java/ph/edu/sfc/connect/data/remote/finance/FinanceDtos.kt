package ph.edu.sfc.connect.data.remote.finance

data class FinanceOverviewDto(
    val day: FinanceDayCollectionDto,
    val month: FinanceMonthCollectionDto,
    val receivables: Double,
    val pendingConfirmations: Int
)

data class FinanceDayCollectionDto(
    val date: String,
    val collected: Double,
    val count: Int
)

data class FinanceMonthCollectionDto(
    val label: String,
    val collected: Double,
    val byMethod: Map<String, Double> = emptyMap()
)

data class StudentStatementDto(
    val student: StatementStudentDto,
    val items: List<StatementItemDto> = emptyList(),
    val payments: List<StatementPaymentDto> = emptyList(),
    val totals: StatementTotalsDto
)

data class StatementStudentDto(
    val id: String,
    val lrn: String?,
    val firstName: String,
    val lastName: String
)

data class StatementItemDto(
    val assessmentItemId: String,
    val assessmentId: String,
    val academicYearId: String,
    val academicYearCode: String,
    val name: String,
    val amount: Double,
    val allocatedConfirmed: Double,
    val outstanding: Double
)

data class StatementPaymentDto(
    val id: String,
    val orNumber: String,
    val amount: Double,
    val method: String,
    val status: String,
    val reference: String?,
    val note: String?,
    val paidAt: String,
    val allocations: List<StatementPaymentAllocationDto> = emptyList(),
    val unallocated: Double
)

data class StatementPaymentAllocationDto(
    val assessmentItemId: String,
    val itemName: String,
    val amount: Double
)

data class StatementTotalsDto(
    val totalAssessed: Double,
    val totalPaidConfirmed: Double,
    val totalOutstanding: Double,
    val creditAdvance: Double
)

data class CollectionsReportDto(
    val date: String,
    val rows: List<CollectionRowDto> = emptyList(),
    val totals: CollectionTotalsDto
)

data class CollectionRowDto(
    val id: String,
    val orNumber: String,
    val paidAt: String,
    val studentName: String,
    val method: String,
    val reference: String?,
    val amount: Double,
    val receivedByName: String?,
    val note: String?
)

data class CollectionTotalsDto(
    val amount: Double,
    val count: Int,
    val byMethod: Map<String, Double> = emptyMap()
)

data class AgingReportDto(
    val asOf: String,
    val rows: List<AgingRowDto> = emptyList(),
    val totals: AgingTotalsDto
)

data class AgingRowDto(
    val studentId: String,
    val studentName: String,
    val lrn: String?,
    val academicYearCode: String,
    val issuedOn: String,
    val daysOutstanding: Int,
    val bucket: String,
    val assessed: Double,
    val paid: Double,
    val balance: Double
)

data class AgingTotalsDto(
    val rows: Int,
    val receivables: Double,
    val byBucket: List<AgingBucketTotalDto> = emptyList()
)

data class AgingBucketTotalDto(
    val bucket: String,
    val amount: Double,
    val rows: Int
)
