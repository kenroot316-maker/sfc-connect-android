package ph.edu.sfc.connect.ui.finance

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Locale
import ph.edu.sfc.connect.domain.model.FinanceAgingReport
import ph.edu.sfc.connect.domain.model.FinanceCollectionsReport

internal fun buildFinanceCollectionsCsv(report: FinanceCollectionsReport): String {
    val lines = mutableListOf(
        listOf("Date", "OR Number", "Paid At", "Student", "Method", "Reference", "Amount PHP", "Received By")
            .joinToString(",") { csvField(it) }
    )
    report.rows.forEach { row ->
        lines += listOf(
            report.date,
            row.orNumber,
            row.paidAt,
            row.studentName,
            row.method,
            row.reference.orEmpty(),
            row.amount.toFixedMoney(),
            row.receivedByName.orEmpty()
        ).joinToString(",") { csvField(it) }
    }
    lines += ""
    lines += listOf("TOTAL", "", "", "", "", "", report.totalAmount.toFixedMoney(), "").joinToString(",") { csvField(it) }
    lines += listOf("CONFIRMED RECEIPTS", report.paymentCount.toString()).joinToString(",") { csvField(it) }
    report.byMethod.toSortedMap().forEach { (method, amount) ->
        lines += listOf("BY METHOD", method, amount.toFixedMoney()).joinToString(",") { csvField(it) }
    }
    return "\uFEFF" + lines.joinToString("\r\n")
}

internal fun buildFinanceAgingCsv(report: FinanceAgingReport): String {
    val lines = mutableListOf(
        listOf("Student", "LRN", "Academic Year", "Issued On", "Days Outstanding", "Bucket", "Assessed PHP", "Paid PHP", "Balance PHP")
            .joinToString(",") { csvField(it) }
    )
    report.rows.forEach { row ->
        lines += listOf(
            row.studentName,
            row.lrn.orEmpty(),
            row.academicYearCode,
            row.issuedOn,
            row.daysOutstanding.toString(),
            row.bucket,
            row.assessed.toFixedMoney(),
            row.paid.toFixedMoney(),
            row.balance.toFixedMoney()
        ).joinToString(",") { csvField(it) }
    }
    lines += ""
    lines += listOf("TOTAL RECEIVABLES", "", "", "", "", "", "", "", report.receivables.toFixedMoney())
        .joinToString(",") { csvField(it) }
    report.bucketTotals.forEach { bucket ->
        lines += listOf("BUCKET", bucket.bucket, bucket.rows.toString(), bucket.amount.toFixedMoney())
            .joinToString(",") { csvField(it) }
    }
    lines += listOf("AS OF", report.asOf).joinToString(",") { csvField(it) }
    return "\uFEFF" + lines.joinToString("\r\n")
}

internal fun createFinanceCollectionsCsv(context: Context, report: FinanceCollectionsReport): File =
    writeFinanceCsv(context, "Collections-${safeName(report.date)}.csv", buildFinanceCollectionsCsv(report))

internal fun createFinanceAgingCsv(context: Context, report: FinanceAgingReport): File =
    writeFinanceCsv(context, "Receivables-Aging-${safeName(report.asOf)}.csv", buildFinanceAgingCsv(report))

internal fun shareFinanceCsv(context: Context, file: File, chooserTitle: String) {
    require(file.exists() && file.length() > 0L) { "The finance CSV file is not available." }
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newUri(context.contentResolver, file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
}

private fun writeFinanceCsv(context: Context, name: String, contents: String): File {
    val directory = File(context.cacheDir, "finance-exports")
    if (!directory.exists() && !directory.mkdirs()) {
        throw IllegalStateException("The finance export folder could not be created.")
    }
    return File(directory, name).apply {
        writeText(contents, StandardCharsets.UTF_8)
    }
}

private fun csvField(value: String): String =
    "\"" + value.replace("\"", "\"\"") + "\""

private fun Double.toFixedMoney(): String = String.format(Locale.US, "%.2f", this)

private fun safeName(value: String): String =
    value.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "report" }
