package com.billingpro.admin.services

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.billingpro.admin.models.GlobalSettings
import com.billingpro.admin.models.Invoice
import com.billingpro.admin.utils.CurrencyFormatter
import com.billingpro.admin.utils.DateUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InvoicePdfGenerator @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun generateInvoicePdf(invoice: Invoice, settings: GlobalSettings): File {
        val dir = File(context.filesDir, "invoices").apply { mkdirs() }
        val safeNumber = invoice.invoiceNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "Invoice_${safeNumber}_${DateUtils.formatFileTimestamp()}.pdf")

        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas

        val titlePaint = Paint().apply { color = Color.parseColor("#0B132B"); textSize = 20f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val headerPaint = Paint().apply { color = Color.parseColor("#1E3A8A"); textSize = 13f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val bodyPaint = Paint().apply { color = Color.parseColor("#1E293B"); textSize = 11f; isAntiAlias = true }
        val mutedPaint = Paint().apply { color = Color.parseColor("#64748B"); textSize = 10f; isAntiAlias = true }
        val linePaint = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f }

        val sym = settings.currencySymbol.ifBlank { "₹" }
        var y = 48f
        canvas.drawText(settings.businessName.ifBlank { "Billing Pro" }, 40f, y, titlePaint)
        canvas.drawText("INVOICE #${invoice.invoiceNumber}", 390f, y, headerPaint)
        y += 18f
        if (settings.businessAddress.isNotBlank()) canvas.drawText(settings.businessAddress.take(70), 40f, y, mutedPaint)
        canvas.drawText("Date: ${DateUtils.formatDate(invoice.createdAt)}", 390f, y, bodyPaint)
        y += 15f
        if (settings.callNumber.isNotBlank()) canvas.drawText("Phone: ${settings.callNumber}", 40f, y, mutedPaint)
        canvas.drawText("Status: ${invoice.paymentStatus.name}", 390f, y, headerPaint)
        y += 24f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 20f
        canvas.drawText("BILL TO", 40f, y, headerPaint)
        y += 16f
        canvas.drawText(invoice.customerName, 40f, y, bodyPaint)
        y += 14f
        if (invoice.customerPhone.isNotBlank()) { canvas.drawText("Phone: ${invoice.customerPhone}", 40f, y, mutedPaint); y += 14f }
        if (invoice.customerAddress.isNotBlank()) { canvas.drawText(invoice.customerAddress.take(80), 40f, y, mutedPaint); y += 14f }
        y += 14f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 18f
        canvas.drawText("Item", 40f, y, headerPaint); canvas.drawText("Qty", 320f, y, headerPaint); canvas.drawText("Rate", 385f, y, headerPaint); canvas.drawText("Total", 475f, y, headerPaint)
        y += 8f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 18f
        invoice.items.take(24).forEach { item ->
            canvas.drawText(item.productName.take(38), 40f, y, bodyPaint)
            canvas.drawText(item.quantity.toString(), 320f, y, bodyPaint)
            canvas.drawText(CurrencyFormatter.format(item.unitPrice, sym), 385f, y, bodyPaint)
            canvas.drawText(CurrencyFormatter.format(item.lineTotal, sym), 475f, y, bodyPaint)
            y += 18f
        }
        y += 10f
        canvas.drawLine(340f, y, 555f, y, linePaint)
        y += 18f
        listOf(
            Triple("Subtotal:", invoice.subtotal, false),
            Triple("Discount:", -invoice.discountAmount, false),
            Triple("Tax:", invoice.taxAmount, false),
            Triple("Grand Total:", invoice.grandTotal, true),
            Triple("Paid Amount:", invoice.paidAmount, false),
            Triple("Due Amount:", invoice.dueAmount, true)
        ).forEach { (label, amount, bold) ->
            val p = if (bold) headerPaint else bodyPaint
            canvas.drawText(label, 350f, y, p)
            canvas.drawText(CurrencyFormatter.format(amount, sym), 475f, y, p)
            y += 17f
        }
        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun buildShareIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
