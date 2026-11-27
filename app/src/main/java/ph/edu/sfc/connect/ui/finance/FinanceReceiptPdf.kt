package ph.edu.sfc.connect.ui.finance

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import ph.edu.sfc.connect.domain.model.FinanceReceiptAllocation

internal data class FinanceReceiptPdfData(
    val orNumber: String,
    val studentName: String,
    val amount: Double,
    val method: String,
    val status: String,
    val paidAt: String,
    val allocations: List<FinanceReceiptAllocation>,
    val unallocated: Double
)

internal data class CreatedFinanceReceiptPdf(val file: File, val pageCount: Int)

private val ReceiptPdfMoney = java.text.NumberFormat.getCurrencyInstance(Locale("en", "PH"))
private val ReceiptPdfDate = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", Locale.ENGLISH)
    .withZone(ZoneId.of("Asia/Manila"))

internal fun createFinanceReceiptPdf(context: Context, receipt: FinanceReceiptPdfData): CreatedFinanceReceiptPdf {
    require(receipt.orNumber.isNotBlank()) { "The official receipt number is missing." }
    require(receipt.amount.isFinite() && receipt.amount > 0.0) { "The receipt amount is invalid." }

    val directory = File(context.cacheDir, "finance-receipts")
    if (!directory.exists() && !directory.mkdirs()) {
        throw IllegalStateException("The receipt cache folder could not be created.")
    }
    val safeOr = receipt.orNumber.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "receipt" }
    val file = File(directory, "SFC-Receipt-$safeOr.pdf")
    val document = PdfDocument()
    val chunks = receipt.allocations.chunked(18).ifEmpty { listOf(emptyList()) }
    val pageWidth = 595
    val pageHeight = 842

    fun paint(color: Int, size: Float, bold: Boolean = false): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
    val ink = android.graphics.Color.rgb(63, 42, 32)
    val muted = android.graphics.Color.rgb(128, 110, 98)
    val gold = android.graphics.Color.rgb(182, 141, 78)
    val green = android.graphics.Color.rgb(45, 104, 77)
    val rule = android.graphics.Color.rgb(224, 215, 202)
    val headingPaint = paint(ink, 21f, true)
    val subtitlePaint = paint(muted, 9f, true)
    val bodyPaint = paint(ink, 11f)
    val labelPaint = paint(muted, 9f)
    val boldPaint = paint(ink, 11f, true)
    val amountPaint = paint(ink, 25f, true)
    val goldPaint = paint(gold, 10f, true)
    val greenPaint = paint(green, 10f, true)
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rule; strokeWidth = 1f }

    val localPaidAt = runCatching { ReceiptPdfDate.format(Instant.parse(receipt.paidAt)) }
        .getOrElse { receipt.paidAt }

    try {
        chunks.forEachIndexed { pageIndex, lines ->
            val page = document.startPage(
                PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
            )
            val canvas = page.canvas
            canvas.drawText("SFC CONNECT", 48f, 56f, headingPaint)
            canvas.drawText("FINANCE OFFICE  ·  OFFICIAL RECEIPT COPY", 48f, 77f, subtitlePaint)
            canvas.drawLine(48f, 96f, 547f, 96f, linePaint)

            var y = 130f
            if (pageIndex == 0) {
                canvas.drawText("OFFICIAL RECEIPT NUMBER", 48f, y, labelPaint)
                y += 31f
                canvas.drawText(receipt.orNumber, 48f, y, paint(ink, 23f, true))
                y += 27f
                canvas.drawText("AMOUNT RECEIVED", 48f, y, labelPaint)
                y += 31f
                canvas.drawText(ReceiptPdfMoney.format(receipt.amount), 48f, y, amountPaint)
                y += 42f

                fun detail(label: String, value: String) {
                    canvas.drawText(label, 48f, y, labelPaint)
                    canvas.drawText(value.take(68), 190f, y, bodyPaint)
                    y += 22f
                }
                detail("Received from", receipt.studentName)
                detail("Date and time", localPaidAt)
                detail("Payment method", receipt.method.replace('_', ' '))
                detail("Ledger status", receipt.status)
                y += 8f
                canvas.drawLine(48f, y, 547f, y, linePaint)
                y += 24f
                canvas.drawText("PAYMENT ALLOCATION", 48f, y, subtitlePaint)
            } else {
                canvas.drawText("RECEIPT DETAIL CONTINUED  ·  OR ${receipt.orNumber}", 48f, y, subtitlePaint)
                y += 28f
                canvas.drawText("PAYMENT ALLOCATION", 48f, y, subtitlePaint)
            }
            y += 22f

            if (lines.isEmpty() && pageIndex == 0) {
                canvas.drawText("No assessment item allocation was returned for this payment.", 48f, y, bodyPaint)
                y += 22f
            }
            lines.forEach { allocation ->
                val rowPaint = paint(ink, 10f)
                var name = allocation.itemName
                while (rowPaint.measureText(name) > 360f && name.length > 6) {
                    name = name.dropLast(4) + "…"
                }
                canvas.drawText(name, 48f, y, rowPaint)
                val amount = ReceiptPdfMoney.format(allocation.amount)
                canvas.drawText(amount, 547f - bodyPaint.measureText(amount), y, boldPaint)
                y += 18f
            }

            val isLastPage = pageIndex == chunks.lastIndex
            if (isLastPage) {
                y += 14f
                canvas.drawLine(48f, y, 547f, y, linePaint)
                y += 24f
                if (receipt.unallocated > 0.005) {
                    canvas.drawText("UNALLOCATED CREDIT / ADVANCE", 48f, y, goldPaint)
                    val credit = ReceiptPdfMoney.format(receipt.unallocated)
                    canvas.drawText(credit, 547f - boldPaint.measureText(credit), y, boldPaint)
                    y += 26f
                }
                canvas.drawText("Computer-generated copy of a server-issued finance receipt.", 48f, 778f, labelPaint)
                canvas.drawText("The OR number remains the school's ledger reference.", 48f, 794f, labelPaint)
            }
            document.finishPage(page)
        }

        FileOutputStream(file).use { document.writeTo(it) }
    } finally {
        document.close()
    }
    return CreatedFinanceReceiptPdf(file, chunks.size)
}

internal fun shareFinanceReceiptPdf(context: Context, file: File) {
    require(file.exists() && file.length() > 0L) { "The receipt PDF file is not available." }
    val uri: Uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newUri(context.contentResolver, file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share receipt PDF"))
}

internal fun printFinanceReceiptPdf(context: Context, pdf: CreatedFinanceReceiptPdf) {
    require(pdf.file.exists() && pdf.file.length() > 0L) { "The receipt PDF file is not available." }
    val manager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        ?: throw IllegalStateException("Android printing is not available on this device.")
    manager.print(
        "SFC-Receipt-${pdf.file.nameWithoutExtension}",
        FinanceReceiptPrintAdapter(pdf.file, pdf.pageCount),
        PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
    )
}

private class FinanceReceiptPrintAdapter(
    private val source: File,
    private val pageCount: Int
) : PrintDocumentAdapter() {
    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder(source.name)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(pageCount)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal,
        callback: WriteResultCallback
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onWriteCancelled()
            return
        }
        try {
            FileInputStream(source).use { input ->
                FileOutputStream(destination.fileDescriptor).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (error: Exception) {
            callback.onWriteFailed(error.message ?: "The receipt PDF could not be sent to the printer.")
        }
    }
}
