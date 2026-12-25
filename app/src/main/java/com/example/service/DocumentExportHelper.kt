package com.example.service

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.SaleItemEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object DocumentExportHelper {

    fun sharePdfInvoice(
        context: Context,
        customer: CustomerEntity,
        items: List<SaleItemEntity>,
        totalPaid: Double,
        totalDebt: Double
    ) {
        try {
            val pdfDoc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
            val page = pdfDoc.startPage(pageInfo)
            val canvas = page.canvas

            val paint = Paint().apply { isAntiAlias = true }

            // Header Background
            paint.color = android.graphics.Color.parseColor("#0F3227")
            canvas.drawRect(0f, 0f, 595f, 110f, paint)

            // Gold accent line
            paint.color = android.graphics.Color.parseColor("#D4AF37")
            canvas.drawRect(0f, 106f, 595f, 110f, paint)

            // Shop Branding
            paint.color = android.graphics.Color.WHITE
            paint.textSize = 22f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("SPIN GHAR MOBILE (سپین غر موبایل)", 30f, 45f, paint)

            paint.textSize = 11f
            paint.typeface = Typeface.DEFAULT
            paint.color = android.graphics.Color.parseColor("#E0E0E0")
            canvas.drawText("پته: لوګر ولایت، مرکز، حسین خیل ټاور، دوکان نمبر 14-15", 30f, 68f, paint)
            canvas.drawText("اړیکې: 0776416466 / 0744444792 (شفیق الله)", 30f, 85f, paint)

            // Invoice Details Box
            paint.color = android.graphics.Color.parseColor("#F4F6F8")
            canvas.drawRoundRect(30f, 130f, 565f, 210f, 12f, 12f, paint)

            paint.color = android.graphics.Color.parseColor("#1B2E25")
            paint.textSize = 14f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("CUSTOMER INVOICE / د حساب پاڼه", 45f, 155f, paint)

            paint.textSize = 11f
            paint.typeface = Typeface.DEFAULT
            paint.color = android.graphics.Color.parseColor("#333333")
            canvas.drawText("Customer Name: ${customer.name}", 45f, 178f, paint)
            canvas.drawText("Phone: ${customer.phone}", 45f, 195f, paint)

            val curDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            canvas.drawText("Date: $curDate", 380f, 178f, paint)
            canvas.drawText("Address: ${customer.address}", 380f, 195f, paint)

            // Table Header
            paint.color = android.graphics.Color.parseColor("#00B074")
            canvas.drawRoundRect(30f, 230f, 565f, 260f, 6f, 6f, paint)

            paint.color = android.graphics.Color.WHITE
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 11f
            canvas.drawText("#", 45f, 250f, paint)
            canvas.drawText("Item / Description", 80f, 250f, paint)
            canvas.drawText("Date & Time", 340f, 250f, paint)
            canvas.drawText("Price (AFN)", 470f, 250f, paint)

            // Table Rows
            var y = 285f
            paint.typeface = Typeface.DEFAULT
            paint.color = android.graphics.Color.parseColor("#222222")

            var totalItemsPrice = 0.0
            items.forEachIndexed { index, item ->
                if (y < 700f) {
                    if (index % 2 == 1) {
                        val rowBg = Paint().apply { color = android.graphics.Color.parseColor("#F9FBF9") }
                        canvas.drawRect(30f, y - 16f, 565f, y + 8f, rowBg)
                    }

                    canvas.drawText("${index + 1}", 45f, y, paint)
                    val displayItemName = if (item.itemName.length > 38) item.itemName.take(35) + "..." else item.itemName
                    canvas.drawText(displayItemName, 80f, y, paint)
                    canvas.drawText("${item.year}-${item.month}-${item.day} ${item.hour}:${item.minute}", 340f, y, paint)
                    canvas.drawText("${item.itemPrice} AFN", 470f, y, paint)
                    totalItemsPrice += item.itemPrice
                    y += 24f
                }
            }

            // Summary section
            paint.color = android.graphics.Color.parseColor("#EEEEEE")
            canvas.drawLine(30f, y + 10f, 565f, y + 10f, paint)

            y += 35f
            paint.color = android.graphics.Color.parseColor("#111111")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 12f
            canvas.drawText("Total Purchased: ${totalItemsPrice} AFN", 340f, y, paint)

            y += 20f
            paint.color = android.graphics.Color.parseColor("#008955")
            canvas.drawText("Cash Paid Deducted: ${totalPaid} AFN", 340f, y, paint)

            y += 20f
            paint.color = android.graphics.Color.parseColor("#C62828")
            canvas.drawText("Outstanding Balance / Debt: ${totalDebt} AFN", 340f, y, paint)

            // Footer
            paint.color = android.graphics.Color.parseColor("#888888")
            paint.textSize = 9f
            paint.typeface = Typeface.DEFAULT
            canvas.drawText("پته: لوګر ولایت، مرکز، حسین خیل ټاور، دوکان نمبر 14-15 • سپین غر موبایل سنټر", 100f, 810f, paint)

            pdfDoc.finishPage(page)

            val file = File(context.cacheDir, "Invoice_${customer.name.replace(" ", "_")}.pdf")
            val outputStream = FileOutputStream(file)
            pdfDoc.writeTo(outputStream)
            outputStream.close()
            pdfDoc.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Invoice - Spin Ghar Mobile - ${customer.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share PDF Invoice via"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun shareWordInvoice(
        context: Context,
        customer: CustomerEntity,
        items: List<SaleItemEntity>,
        totalPaid: Double,
        totalDebt: Double
    ) {
        try {
            val curDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            var totalPurchased = 0.0
            val sb = StringBuilder()
            sb.append("<html xmlns:o='urn:schemas-microsoft-com:office:office' xmlns:w='urn:schemas-microsoft-com:office:word' xmlns='http://www.w3.org/TR/REC-html40'>")
            sb.append("<head><title>Spin Ghar Mobile Invoice</title><meta charset='utf-8'></head>")
            sb.append("<body style='font-family: Arial, sans-serif; padding: 20px;'>")
            sb.append("<div style='background-color: #0F3227; color: white; padding: 18px; border-radius: 8px;'>")
            sb.append("<h1 style='margin: 0; color: #00B074;'>SPIN GHAR MOBILE (سپین غر موبایل)</h1>")
            sb.append("<p style='margin: 4px 0 0 0;'>پته: لوګر ولایت، مرکز، حسین خیل ټاور، دوکان نمبر 14-15</p>")
            sb.append("<p style='margin: 2px 0 0 0;'>اړیکې: 0776416466 / 0744444792 (شفیق الله) • سپین غر موبایل سنټر</p>")
            sb.append("</div>")

            sb.append("<div style='margin-top: 15px; padding: 12px; background-color: #F4F6F8; border-radius: 6px;'>")
            sb.append("<h3>Customer Account Statement / د مشتری د حساب تفصیل</h3>")
            sb.append("<p><strong>Customer:</strong> ${customer.name}<br/>")
            sb.append("<strong>Phone:</strong> ${customer.phone}<br/>")
            sb.append("<strong>Address:</strong> ${customer.address}<br/>")
            sb.append("<strong>Statement Date:</strong> $curDate</p>")
            sb.append("</div>")

            sb.append("<table border='1' cellspacing='0' cellpadding='8' style='width: 100%; border-collapse: collapse; margin-top: 15px;'>")
            sb.append("<tr style='background-color: #00B074; color: white;'><th>#</th><th>Item / Service</th><th>Date & Time</th><th>Status</th><th>Price (AFN)</th></tr>")

            items.forEachIndexed { i, item ->
                totalPurchased += item.itemPrice
                sb.append("<tr>")
                sb.append("<td>${i + 1}</td>")
                sb.append("<td>${item.itemName}</td>")
                sb.append("<td>${item.year}-${item.month}-${item.day} ${item.hour}:${item.minute} ${if (item.isAm) "AM" else "PM"}</td>")
                sb.append("<td>${item.status}</td>")
                sb.append("<td>${item.itemPrice} AFN</td>")
                sb.append("</tr>")
            }
            sb.append("</table>")

            sb.append("<div style='margin-top: 20px; text-align: right;'>")
            sb.append("<p><strong>Total Items Price:</strong> ${totalPurchased} AFN</p>")
            sb.append("<p style='color: green;'><strong>Total Cash Paid:</strong> ${totalPaid} AFN</p>")
            sb.append("<p style='color: red;'><strong>Outstanding Debt Balance:</strong> ${totalDebt} AFN</p>")
            sb.append("</div>")

            sb.append("<hr/><p style='text-align: center; color: #888;'>Spin Ghar Mobile Management System</p>")
            sb.append("</body></html>")

            val file = File(context.cacheDir, "Statement_${customer.name.replace(" ", "_")}.doc")
            val outputStream = FileOutputStream(file)
            outputStream.write(sb.toString().toByteArray(Charsets.UTF_8))
            outputStream.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/msword"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Customer Report - Spin Ghar Mobile - ${customer.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Word Document via"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun shareImageInvoice(
        context: Context,
        customer: CustomerEntity,
        items: List<SaleItemEntity>,
        totalPaid: Double,
        totalDebt: Double
    ) {
        try {
            val width = 1080
            val height = 1520
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Background
            val bgPaint = Paint().apply { color = android.graphics.Color.parseColor("#0B1914") }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Card container
            val cardPaint = Paint().apply { color = android.graphics.Color.parseColor("#132A22") }
            val borderPaint = Paint().apply {
                color = android.graphics.Color.parseColor("#00B074")
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            val rectF = RectF(40f, 40f, (width - 40).toFloat(), (height - 40).toFloat())
            canvas.drawRoundRect(rectF, 28f, 28f, cardPaint)
            canvas.drawRoundRect(rectF, 28f, 28f, borderPaint)

            val textPaint = Paint().apply { isAntiAlias = true }

            // Header Banner
            val headerPaint = Paint().apply { color = android.graphics.Color.parseColor("#081B15") }
            canvas.drawRoundRect(RectF(60f, 60f, (width - 60).toFloat(), 240f), 20f, 20f, headerPaint)

            textPaint.color = android.graphics.Color.parseColor("#00E699")
            textPaint.textSize = 42f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("SPIN GHAR MOBILE", 90f, 130f, textPaint)

            textPaint.color = android.graphics.Color.parseColor("#D4AF37")
            textPaint.textSize = 34f
            canvas.drawText("سپین غر موبایل", (width - 320).toFloat(), 130f, textPaint)

            textPaint.color = android.graphics.Color.parseColor("#CCCCCC")
            textPaint.textSize = 22f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText("پته: لوګر ولایت، مرکز، حسین خیل ټاور، دوکان نمبر 14-15", 90f, 175f, textPaint)
            canvas.drawText("📞 0776416466 / 0744444792 (شفیق الله)", 90f, 210f, textPaint)

            // Customer Info Box
            val custBoxPaint = Paint().apply { color = android.graphics.Color.parseColor("#1B3A30") }
            canvas.drawRoundRect(RectF(60f, 260f, (width - 60).toFloat(), 390f), 16f, 16f, custBoxPaint)

            textPaint.color = android.graphics.Color.WHITE
            textPaint.textSize = 26f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("Customer: ${customer.name}", 90f, 305f, textPaint)

            textPaint.color = android.graphics.Color.parseColor("#A0D5C3")
            textPaint.textSize = 22f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText("Phone: ${customer.phone}", 90f, 345f, textPaint)
            canvas.drawText("Address: ${customer.address}", 540f, 345f, textPaint)

            val curDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            canvas.drawText("Date: $curDate", 540f, 305f, textPaint)

            // Table Header
            val tblHeaderPaint = Paint().apply { color = android.graphics.Color.parseColor("#00B074") }
            canvas.drawRoundRect(RectF(60f, 415f, (width - 60).toFloat(), 475f), 12f, 12f, tblHeaderPaint)

            textPaint.color = android.graphics.Color.BLACK
            textPaint.textSize = 22f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("#", 90f, 452f, textPaint)
            canvas.drawText("Item / Description", 160f, 452f, textPaint)
            canvas.drawText("Date", 640f, 452f, textPaint)
            canvas.drawText("Price (AFN)", 840f, 452f, textPaint)

            // Table rows
            var rowY = 525f
            var totalPurchased = 0.0
            textPaint.typeface = Typeface.DEFAULT
            textPaint.color = android.graphics.Color.WHITE

            items.take(12).forEachIndexed { i, item ->
                totalPurchased += item.itemPrice
                if (i % 2 == 1) {
                    val rPaint = Paint().apply { color = android.graphics.Color.parseColor("#173127") }
                    canvas.drawRect(60f, rowY - 32f, (width - 60).toFloat(), rowY + 12f, rPaint)
                }
                textPaint.textSize = 21f
                canvas.drawText("${i + 1}", 90f, rowY, textPaint)
                val name = if (item.itemName.length > 32) item.itemName.take(29) + "..." else item.itemName
                canvas.drawText(name, 160f, rowY, textPaint)
                canvas.drawText("${item.year}-${item.month}-${item.day}", 640f, rowY, textPaint)
                canvas.drawText("${item.itemPrice} AFN", 840f, rowY, textPaint)
                rowY += 46f
            }

            // Summary Totals Card
            val sumPaint = Paint().apply { color = android.graphics.Color.parseColor("#0D221B") }
            canvas.drawRoundRect(RectF(60f, 1150f, (width - 60).toFloat(), 1380f), 16f, 16f, sumPaint)

            textPaint.color = android.graphics.Color.WHITE
            textPaint.textSize = 24f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("Total Purchases:", 100f, 1205f, textPaint)
            canvas.drawText("${totalPurchased} AFN", 720f, 1205f, textPaint)

            textPaint.color = android.graphics.Color.parseColor("#00E676")
            canvas.drawText("Cash Paid Deducted:", 100f, 1255f, textPaint)
            canvas.drawText("${totalPaid} AFN", 720f, 1255f, textPaint)

            textPaint.color = android.graphics.Color.parseColor("#FF5252")
            canvas.drawText("Remaining Outstanding Debt:", 100f, 1305f, textPaint)
            canvas.drawText("${totalDebt} AFN", 720f, 1305f, textPaint)

            // Footer
            textPaint.color = android.graphics.Color.parseColor("#7FA396")
            textPaint.textSize = 20f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText("پته: لوګر، مرکز، حسین خیل ټاور، دوکان ۱۴-۱۵ • سپین غر موبایل سنټر", 180f, 1440f, textPaint)

            val file = File(context.cacheDir, "Invoice_${customer.name.replace(" ", "_")}.jpg")
            val outputStream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
            outputStream.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Invoice Image - Spin Ghar Mobile - ${customer.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Invoice Image via"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
