package ph.edu.sfc.connect.ui.finance

import org.junit.Assert.assertTrue
import org.junit.Test
import ph.edu.sfc.connect.domain.model.FinanceAgingBucket
import ph.edu.sfc.connect.domain.model.FinanceAgingReport
import ph.edu.sfc.connect.domain.model.FinanceAgingRow
import ph.edu.sfc.connect.domain.model.FinanceCollectionRow
import ph.edu.sfc.connect.domain.model.FinanceCollectionsReport

class FinanceReportExportTest {
    @Test
    fun collectionsCsvEscapesTextAndIncludesReferenceAndTotals() {
        val report = FinanceCollectionsReport(
            date = "2026-11-27",
            rows = listOf(
                FinanceCollectionRow(
                    orNumber = "2026-0018",
                    paidAt = "2026-11-27T10:30:00.000Z",
                    studentName = "Santos, Jane",
                    method = "GCASH",
                    amount = 1250.0,
                    receivedByName = "A\"B",
                    reference = "ref,123"
                )
            ),
            totalAmount = 1250.0,
            paymentCount = 1,
            byMethod = mapOf("GCASH" to 1250.0)
        )
        val csv = buildFinanceCollectionsCsv(report)
        assertTrue(csv.contains("\"Santos, Jane\""))
        assertTrue(csv.contains("\"ref,123\""))
        assertTrue(csv.contains("\"A\"\"B\""))
        assertTrue(csv.contains("1250.00"))
        assertTrue(csv.contains("CONFIRMED RECEIPTS"))
    }

    @Test
    fun agingCsvExportsOutstandingRowsAndBucketTotals() {
        val report = FinanceAgingReport(
            asOf = "2026-11-27",
            rows = listOf(
                FinanceAgingRow(
                    studentId = "student-1",
                    studentName = "Doe, John",
                    lrn = "123456789012",
                    academicYearCode = "2026-2027",
                    issuedOn = "2026-06-01",
                    daysOutstanding = 179,
                    bucket = "90+",
                    assessed = 5000.0,
                    paid = 1000.0,
                    balance = 4000.0
                )
            ),
            receivables = 4000.0,
            bucketTotals = listOf(FinanceAgingBucket("90+", 4000.0, 1))
        )
        val csv = buildFinanceAgingCsv(report)
        assertTrue(csv.contains("\"Doe, John\""))
        assertTrue(csv.contains("2026-2027"))
        assertTrue(csv.contains("4000.00"))
        assertTrue(csv.contains("\"90+\""))
    }
}
