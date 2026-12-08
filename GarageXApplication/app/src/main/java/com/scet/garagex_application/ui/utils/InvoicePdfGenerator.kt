package com.scet.garagex_application.ui.utils

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.scet.garagex_application.data.remote.dto.BillDto
import java.io.File
import java.io.FileOutputStream

object InvoicePdfGenerator {

    fun generateAndShareInvoice(context: Context, bill: BillDto): Result<Unit> {
        return runCatching {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            val titlePaint = Paint().apply {
                color = Color.parseColor("#6B1D2F")
                textSize = 24f
                isFakeBoldText = true
            }
            val headerPaint = Paint().apply {
                color = Color.parseColor("#222222")
                textSize = 14f
                isFakeBoldText = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#333333")
                textSize = 12f
            }
            val mutedPaint = Paint().apply {
                color = Color.parseColor("#666666")
                textSize = 11f
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#CCCCCC")
                strokeWidth = 1.5f
            }

            var y = 60f
            canvas.drawText("GarejX Automotive Workshop", 45f, y, titlePaint)
            y += 22f
            canvas.drawText("Official Tax Invoice & Service Receipt", 45f, y, mutedPaint)
            y += 18f
            canvas.drawLine(45f, y, 550f, y, linePaint)

            y += 28f
            val shortId = bill.getEffectiveId().takeLast(8).uppercase().ifBlank { "GXINV" }
            canvas.drawText("Invoice #: GX-$shortId", 45f, y, headerPaint)
            canvas.drawText("Status: ${bill.paymentStatus ?: "PENDING"}", 380f, y, headerPaint)
            y += 20f
            canvas.drawText("Customer: ${bill.customer?.name ?: "GarejX Customer"}", 45f, y, bodyPaint)
            canvas.drawText("Method: ${bill.paymentMethod ?: "CASH"}", 380f, y, bodyPaint)
            y += 18f
            if (!bill.customer?.phone.isNullOrBlank()) {
                canvas.drawText("Phone: ${bill.customer?.phone}", 45f, y, bodyPaint)
                y += 18f
            }
            if (!bill.createdAt.isNullOrBlank()) {
                canvas.drawText("Date: ${bill.createdAt.take(10)}", 45f, y, bodyPaint)
                y += 18f
            }

            y += 10f
            canvas.drawLine(45f, y, 550f, y, linePaint)
            y += 22f
            canvas.drawText("Service / Part", 45f, y, headerPaint)
            canvas.drawText("Qty", 350f, y, headerPaint)
            canvas.drawText("Rate", 420f, y, headerPaint)
            canvas.drawText("Total", 495f, y, headerPaint)
            y += 10f
            canvas.drawLine(45f, y, 550f, y, linePaint)
            y += 22f

            val items = bill.items ?: emptyList()
            for (item in items) {
                val qty = item.quantity ?: 1
                val price = item.price?.toInt() ?: 0
                val total = item.total?.toInt() ?: (qty * price)
                val name = (item.name ?: "Service").take(38)
                canvas.drawText(name, 45f, y, bodyPaint)
                canvas.drawText("$qty", 355f, y, bodyPaint)
                canvas.drawText("Rs. $price", 415f, y, bodyPaint)
                canvas.drawText("Rs. $total", 490f, y, bodyPaint)
                y += 22f
                if (y > 720f) break
            }

            y += 8f
            canvas.drawLine(45f, y, 550f, y, linePaint)
            y += 24f
            canvas.drawText("Subtotal:", 360f, y, bodyPaint)
            canvas.drawText("Rs. ${bill.subtotal?.toInt() ?: 0}", 485f, y, bodyPaint)
            y += 20f
            canvas.drawText("GST / Tax:", 360f, y, bodyPaint)
            canvas.drawText("Rs. ${bill.tax?.toInt() ?: 0}", 485f, y, bodyPaint)
            y += 20f
            if ((bill.discount ?: 0.0) > 0) {
                canvas.drawText("Discount:", 360f, y, bodyPaint)
                canvas.drawText("-Rs. ${bill.discount?.toInt() ?: 0}", 485f, y, bodyPaint)
                y += 20f
            }
            y += 6f
            canvas.drawLine(350f, y, 550f, y, linePaint)
            y += 24f
            canvas.drawText("Grand Total:", 360f, y, titlePaint.apply { textSize = 16f })
            canvas.drawText("Rs. ${bill.grandTotal?.toInt() ?: 0}", 480f, y, titlePaint)

            y += 45f
            canvas.drawText("Thank you for trusting GarejX Automotive Care.", 45f, y, mutedPaint)

            doc.finishPage(page)

            val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
            val pdfFile = File(dir, "GarejX_Invoice_$shortId.pdf")
            FileOutputStream(pdfFile).use { fos ->
                doc.writeTo(fos)
            }
            doc.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "GarejX Invoice GX-$shortId")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share / Save PDF Receipt"))
        }
    }
}
