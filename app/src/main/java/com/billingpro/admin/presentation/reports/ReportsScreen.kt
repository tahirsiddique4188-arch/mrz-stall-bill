package com.billingpro.admin.presentation.reports

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billingpro.admin.core.ui.components.GlassCard
import com.billingpro.admin.core.ui.components.InteractiveSalesAreaChart
import com.billingpro.admin.core.ui.components.MetricStatCard
import com.billingpro.admin.core.ui.theme.AccentAmber
import com.billingpro.admin.core.ui.theme.AccentBlue
import com.billingpro.admin.core.ui.theme.AccentCyan
import com.billingpro.admin.core.ui.theme.AccentGreen
import com.billingpro.admin.core.ui.theme.AccentPurple
import com.billingpro.admin.core.ui.theme.AccentRose
import com.billingpro.admin.core.ui.theme.TextPrimary
import com.billingpro.admin.core.ui.theme.TextSecondary
import com.billingpro.admin.models.ReportPeriod
import com.billingpro.admin.utils.CurrencyFormatter

@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val r = state.report
    val sym = state.settings.currencySymbol.ifBlank { "₹" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = state.period == period,
                        onClick = { viewModel.selectPeriod(period) },
                        label = { Text(period.label) }
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    viewModel.exportCsvIntent()?.let { intent ->
                        context.startActivity(Intent.createChooser(intent, "Export Report CSV"))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null)
                Text("  Export ${r.period.label} Report (CSV)")
            }
        }

        if (!state.message.isNullOrBlank()) {
            item { Text(state.message.orEmpty(), color = AccentCyan, style = MaterialTheme.typography.labelMedium) }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricStatCard("Period Revenue", CurrencyFormatter.formatCompact(r.totalRevenue, sym), Icons.Rounded.TrendingUp, AccentGreen, "${r.invoiceCountInPeriod} invoices", Modifier.weight(1f))
                MetricStatCard("Outstanding Dues", CurrencyFormatter.formatCompact(r.totalOutstandingDues, sym), Icons.Rounded.AccountBalanceWallet, AccentRose, "Uncollected", Modifier.weight(1f))
            }
        }

        item {
            GlassCard(accentColor = AccentBlue) {
                Text("Sales Breakdown", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Daily Sales: ${CurrencyFormatter.format(r.dailySales, sym)}", color = TextSecondary)
                Text("Weekly Sales: ${CurrencyFormatter.format(r.weeklySales, sym)}", color = TextSecondary)
                Text("Monthly Sales: ${CurrencyFormatter.format(r.monthlySales, sym)}", color = TextSecondary)
                Text("Yearly Sales: ${CurrencyFormatter.format(r.yearlySales, sym)}", color = AccentCyan)
            }
        }

        item {
            GlassCard(accentColor = AccentCyan) {
                Text("Revenue Trend (${r.period.label})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                InteractiveSalesAreaChart(points = r.trendPoints, currencySymbol = sym)
            }
        }

        item {
            GlassCard(accentColor = AccentPurple) {
                Text("Best-Selling Products", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                if (r.bestSellingProducts.isEmpty()) {
                    Text("No product sales recorded in this period.", color = TextSecondary)
                } else {
                    r.bestSellingProducts.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${item.productName} (${item.unitsSold} sold)", color = TextPrimary, modifier = Modifier.weight(1f))
                            Text(CurrencyFormatter.format(item.totalRevenue, sym), color = AccentGreen)
                        }
                    }
                }
            }
        }

        item {
            GlassCard(accentColor = AccentAmber) {
                Text("Stock Valuation Report", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Total Products: ${r.stockSummary.totalProducts} (${r.stockSummary.totalUnitsInStock} units)", color = TextSecondary)
                Text("Inventory Cost Value: ${CurrencyFormatter.format(r.stockSummary.totalInventoryCostValue, sym)}", color = TextSecondary)
                Text("Inventory Retail Value: ${CurrencyFormatter.format(r.stockSummary.totalInventoryRetailValue, sym)}", color = AccentCyan)
                Text("Low Stock: ${r.stockSummary.lowStockCount}  •  Out of Stock: ${r.stockSummary.outOfStockCount}", color = AccentAmber)
            }
        }

        item {
            GlassCard(accentColor = AccentGreen) {
                Text("User Activity Report", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Total Registered: ${r.userActivity.totalUsers} (Approved: ${r.userActivity.approvedUsers}, Pending: ${r.userActivity.pendingUsers})", color = TextSecondary)
                Text("Blocked / Suspended: ${r.userActivity.blockedOrSuspendedUsers}", color = TextSecondary)
                Text("Active Last 7 Days: ${r.userActivity.activeLast7Days}", color = AccentGreen)
                Text("Admin Audit Actions in Period: ${r.userActivity.totalAdminActionsInRange}", color = AccentCyan)
            }
        }
    }
}
