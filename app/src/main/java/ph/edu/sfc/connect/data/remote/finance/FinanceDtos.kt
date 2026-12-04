package ph.edu.sfc.connect.data.remote.finance

data class FinanceOverviewDto(val day: FinanceDayCollectionDto, val month: FinanceMonthCollectionDto, val receivables: Double, val pendingConfirmations: Int)
data class FinanceDayCollectionDto(val date: String, val collected: Double, val count: Int)
data class FinanceMonthCollectionDto(val label: String, val collected: Double, val byMethod: Map<String, Double> = emptyMap())
data class StudentStatementDto(val student: StatementStudentDto, val items: List<StatementItemDto> = emptyList(), val payments: List<StatementPaymentDto> = emptyList(), val totals: StatementTotalsDto)
data class StatementStudentDto(val id: String, val lrn: String?, val firstName: String, val lastName: String)
data class StatementItemDto(val assessmentItemId: String, val assessmentId: String, val academicYearId: String, val academicYearCode: String, val name: String, val amount: Double, val allocatedConfirmed: Double, val outstanding: Double)
data class StatementPaymentDto(val id: String, val orNumber: String, val amount: Double, val method: String, val status: String, val reference: String?, val note: String?, val paidAt: String, val allocations: List<StatementPaymentAllocationDto> = emptyList(), val unallocated: Double)
data class StatementPaymentAllocationDto(val assessmentItemId: String, val itemName: String, val amount: Double)
data class StatementTotalsDto(val totalAssessed: Double, val totalPaidConfirmed: Double, val totalOutstanding: Double, val creditAdvance: Double)
data class CollectionsReportDto(val date: String, val rows: List<CollectionRowDto> = emptyList(), val totals: CollectionTotalsDto)
data class CollectionRowDto(val id: String, val orNumber: String, val paidAt: String, val studentName: String, val method: String, val reference: String?, val amount: Double, val receivedByName: String?, val note: String?)
data class CollectionTotalsDto(val amount: Double, val count: Int, val byMethod: Map<String, Double> = emptyMap())
data class AgingReportDto(val asOf: String, val rows: List<AgingRowDto> = emptyList(), val totals: AgingTotalsDto)
data class AgingRowDto(val studentId: String, val studentName: String, val lrn: String?, val academicYearCode: String, val issuedOn: String, val daysOutstanding: Int, val bucket: String, val assessed: Double, val paid: Double, val balance: Double)
data class AgingTotalsDto(val rows: Int, val receivables: Double, val byBucket: List<AgingBucketTotalDto> = emptyList())
data class AgingBucketTotalDto(val bucket: String, val amount: Double, val rows: Int)

/* Assessment-generation contracts */
data class FinanceAcademicYearsDto(val activeYearId: String?, val years: List<FinanceAcademicYearDto> = emptyList())
data class FinanceAcademicYearDto(val id: String, val code: String, val isActive: Boolean)
data class FinanceSectionDto(val id: String, val name: String, val gradeLevel: String?, val levelType: String?, val enrolled: Int)
data class FinanceBulkAssessmentPreviewDto(val targets: Int, val skipped: Int)
data class FinanceAssessmentCreatedDto(val id: String, val academicYearId: String, val total: Double, val items: List<FinanceAdminAssessmentItemDto> = emptyList())
data class FinanceBulkAssessmentResultDto(val created: Int, val skipped: Int)
data class FinanceCreateAssessmentWriteDto(val studentId: String, val feeItemIds: List<String>, val academicYearId: String)
data class FinanceBulkAssessmentWriteDto(val scope: String, val sectionId: String?, val gradeLevel: String?, val academicYearId: String, val feeItemIds: List<String>)

/* Finance Office contracts */
data class FinanceStudentDto(val id: String, val lrn: String?, val person: FinanceStudentPersonDto)
data class FinanceStudentPersonDto(val firstName: String, val lastName: String)
data class FinanceFeeItemDto(val id: String, val name: String, val amount: Double, val category: String, val gradeLevel: String?, val active: Boolean)
data class FinanceFeeItemWriteDto(val name: String, val amount: Double, val category: String, val gradeLevel: String?, val active: Boolean)
data class FinanceAssessmentPaymentDto(val id: String, val amount: Double, val status: String, val orNumber: String)
data class FinanceAdminAssessmentDto(val id: String, val studentId: String, val academicYearId: String, val academicYearCode: String?, val total: Double, val createdAt: String, val items: List<FinanceAdminAssessmentItemDto> = emptyList(), val student: FinanceStudentDto?, val payments: List<FinanceAssessmentPaymentDto> = emptyList())
data class FinanceAdminAssessmentItemDto(val id: String, val name: String, val amount: Double)
data class FinancePaymentAllocationDto(val assessmentItemId: String, val itemName: String, val amount: Double)
data class FinancePaymentAssessmentDto(val id: String, val academicYearId: String, val items: List<FinancePaymentAssessmentItemDto> = emptyList())
data class FinancePaymentAssessmentItemDto(val name: String, val amount: Double)
data class FinanceReceivedByDto(val name: String)
data class FinanceAdminPaymentDto(
    val id: String, val amount: Double, val method: String, val reference: String?, val orNumber: String, val status: String,
    val paidAt: String, val note: String?, val student: FinanceStudentDto, val assessment: FinancePaymentAssessmentDto?,
    val receivedBy: FinanceReceivedByDto?, val voidedByName: String?, val voidedAt: String?, val voidReason: String?,
    val allocations: List<FinancePaymentAllocationDto> = emptyList()
)
data class FinanceRecordPaymentWriteDto(val studentId: String, val assessmentId: String?, val amount: Double, val method: String, val reference: String?, val note: String?, val allowOverpayment: Boolean, val reissueOfId: String? = null)
data class FinanceRecordedPaymentDto(val id: String, val studentId: String, val orNumber: String, val amount: Double, val method: String, val status: String, val reference: String?, val note: String?, val paidAt: String, val allocations: List<FinancePaymentAllocationDto> = emptyList(), val unallocated: Double)
data class FinanceNoteWriteDto(val note: String)
data class FinanceReasonWriteDto(val reason: String)
data class FinanceMutationResultDto(val id: String? = null, val status: String? = null)


/* Student/Parent demo-gateway contracts; not real payment-provider charges. */
data class FinancePortalPaymentWriteDto(val assessmentId: String, val amount: Double, val method: String)
data class FinancePortalPaymentDto(
    val id: String,
    val orNumber: String,
    val amount: Double,
    val method: String,
    val status: String,
    val reference: String? = null,
    val note: String? = null,
    val paidAt: String? = null
)
