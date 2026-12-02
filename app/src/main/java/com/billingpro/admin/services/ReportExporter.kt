package com.billingpro.admin.services

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.billingpro.admin.models.GlobalSettings
import com.billingpro.admin.models.SalesReport
import com.billingpro.admin.utils.DateUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportExporter @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun exportSalesReportCsv(report: SalesReport, settings: GlobalSettings): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "BillingPro_Report_${report.period.name}_${DateUtils.formatFileTimestamp()}.csv")
        val sb = StringBuilder()
        sb.appendLine("Billing Pro Admin Report")
        sb.appendLine("Business,${escapeCsv(settings.businessName)}")
        sb.appendLine("Period,${report.period.label}")
        sb.appendLine("Currency,${settings.currencyCode}")
        sb.appendLine()
        sb.appendLine("Metric,Value")
        sb.appendLine("Daily Sales,${report.dailySales}")
        sb.appendLine("Weekly Sales,${report.weeklySales}")
        sb.appendLine("Monthly Sales,${report.monthlySales}")
        sb.appendLine("Yearly Sales,${report.yearlySales}")
        sb.appendLine("Period Revenue,${report.totalRevenue}")
        sb.appendLine("Outstanding Dues,${report.totalOutstandingDues}")
        sb.appendLine("Invoices In Period,${report.invoiceCountInPeriod}")
        sb.appendLine("Total Products,${report.stockSummary.totalProducts}")
        sb.appendLine("Low Stock Count,${report.stockSummary.lowStockCount}")
        sb.appendLine("Out Of Stock Count,${report.stockSummary.outOfStockCount}")
        sb.appendLine()
        sb.appendLine("Product Name,SKU,Units Sold,Total Revenue")
        report.bestSellingProducts.forEach {
            sb.appendLine("${escapeCsv(it.productName)},${escapeCsv(it.sku)},${it.unitsSold},${it.totalRevenue}")
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun buildShareCsvIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
