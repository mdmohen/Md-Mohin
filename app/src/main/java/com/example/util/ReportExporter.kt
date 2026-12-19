package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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
import com.example.data.ActivityRecord
import com.example.data.UNION_PUBLIC_BASE_URL
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ReportExporter {

    private fun reportsDir(context: Context): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun generateCsvReport(context: Context, title: String, records: List<ActivityRecord>): File {
        val safeName = "raikot_report_${System.currentTimeMillis()}.csv"
        val file = File(reportsDir(context), safeName)
        val sb = StringBuilder()
        // UTF-8 BOM ensures Excel opens Bengali text cleanly
        sb.append('\uFEFF')
        sb.appendLine("\"$title\"")
        sb.appendLine("শিরোনাম,তারিখ,গ্রাম,ওয়ার্ড,বিভাগ,ধরন,অবস্থা,যাচাইকরণ,বাজেট (টাকা),সূত্র")
        for (r in records) {
            sb.appendLine(
                listOf(
                    r.title,
                    BengaliUtils.formatBanglaDateFromIso(r.eventDateIso),
                    r.village,
                    if (r.ward == 0) "সকল ওয়ার্ড" else BengaliUtils.toBanglaDigits(r.ward),
                    r.category,
                    r.parsedEventType.labelBn,
                    r.parsedStatus.labelBn,
                    r.parsedVerification.labelBn,
                    r.budgetBdt.toString(),
                    r.sourceRef
                ).joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" }
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun generatePdfReport(context: Context, title: String, subtitle: String, records: List<ActivityRecord>): File {
        val pdf = PdfDocument()
        val pageWidth = 595 // A4 points
        val pageHeight = 842
        val margin = 36f
        var pageNumber = 1

        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas: Canvas = page.canvas
        var y = margin + 10f

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E5938")
            textSize = 18f
            isFakeBoldText = true
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#355447")
            textSize = 11f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14211A")
            textSize = 10.5f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D6E0DA")
            strokeWidth = 1f
        }

        fun drawHeader() {
            canvas.drawText("রায়কোট দক্ষিণ ইউনিয়ন – উন্নয়ন ও জনসেবা কার্যক্রম", margin, y, headerPaint)
            y += 20f
            canvas.drawText(title, margin, y, subPaint)
            y += 15f
            canvas.drawText(subtitle, margin, y, subPaint)
            y += 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 18f
        }

        drawHeader()

        if (records.isEmpty()) {
            canvas.drawText("নির্বাচিত পরিসরে কোনো রেকর্ড পাওয়া যায়নি।", margin, y, bodyPaint)
        } else {
            records.forEachIndexed { idx, r ->
                if (y > pageHeight - 90f) {
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = margin + 10f
                    drawHeader()
                }
                val num = BengaliUtils.toBanglaDigits(idx + 1)
                val wardStr = if (r.ward == 0) "সকল ওয়ার্ড" else "ওয়ার্ড ${BengaliUtils.toBanglaDigits(r.ward)}"
                canvas.drawText("$num. ${r.title.take(70)}", margin, y, bodyPaint.apply { isFakeBoldText = true })
                y += 14f
                canvas.drawText(
                    "তারিখ: ${BengaliUtils.formatBanglaDateFromIso(r.eventDateIso)} | $wardStr | গ্রাম: ${r.village}",
                    margin + 12f,
                    y,
                    bodyPaint.apply { isFakeBoldText = false }
                )
                y += 14f
                canvas.drawText(
                    "অবস্থা: ${r.parsedStatus.labelBn} | যাচাই: ${r.parsedVerification.labelBn} | বাজেট: ${BengaliUtils.formatBdt(r.budgetBdt)}",
                    margin + 12f,
                    y,
                    subPaint
                )
                y += 10f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 16f
            }
        }

        canvas.drawText(
            "পৃষ্ঠা ${BengaliUtils.toBanglaDigits(pageNumber)} • উৎস: $UNION_PUBLIC_BASE_URL",
            margin,
            pageHeight - 24f,
            subPaint
        )
        pdf.finishPage(page)

        val file = File(reportsDir(context), "raikot_report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun shareText(context: Context, text: String, subject: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "শেয়ার করুন"))
    }

    fun printPdf(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
