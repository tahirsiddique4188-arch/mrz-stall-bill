package com.billingpro.admin.presentation.dashboard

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billingpro.admin.core.ui.components.GlassCard
import com.billingpro.admin.core.ui.components.InteractiveSalesAreaChart
import com.billingpro.admin.core.ui.components.LoadingStateView
import com.billingpro.admin.core.ui.components.MetricStatCard
import com.billingpro.admin.core.ui.components.StatusPill
import com.billingpro.admin.core.ui.components.UserStatusDonutChart
import com.billingpro.admin.core.ui.theme.AccentAmber
import com.billingpro.admin.core.ui.theme.AccentBlue
import com.billingpro.admin.core.ui.theme.AccentCyan
import com.billingpro.admin.core.ui.theme.AccentGreen
import com.billingpro.admin.core.ui.theme.AccentPurple
import com.billingpro.admin.core.ui.theme.AccentRose
import com.billingpro.admin.core.ui.theme.TextPrimary
import com.billingpro.admin.core.ui.theme.TextSecondary
import com.billingpro.admin.utils.CurrencyFormatter

@Composable
fun DashboardScreen(
    onNavigateToUsers: () -> Unit,
    onNavigateToCustomers: () -> Unit,
    onNavigateToProducts: () -> Unit,
    onNavigateToInvoices: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading) {
        LoadingStateView("Syncing live Firebase metrics...")
        return
    }

    val m = state.metrics
    val sym = state.currencySymbol

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = state.businessName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = "Real-time Firebase Admin overview",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Row 1: Total Sales & Due Amount
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricStatCard(
                    title = "Total Sales",
                    value = CurrencyFormatter.formatCompact(m.totalSales, sym),
                    subtitle = "${m.totalInvoices} invoices",
                    icon = Icons.Rounded.TrendingUp,
                    accentColor = AccentGreen,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToInvoices
                )
                MetricStatCard(
                    title = "Total Due Amount",
                    value = CurrencyFormatter.formatCompact(m.totalDueAmount, sym),
                    subtitle = "Outstanding balance",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    accentColor = AccentRose,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToInvoices
                )
            }
        }

        // Row 2: Total Registered & Pending Users
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricStatCard(
                    title = "Registered Users",
                    value = m.totalUsers.toString(),
                    icon = Icons.Rounded.Group,
                    accentColor = AccentBlue,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToUsers
                )
                MetricStatCard(
                    title = "Pending Approval",
                    value = m.pendingUsers.toString(),
                    icon = Icons.Rounded.HourglassTop,
                    accentColor = AccentAmber,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToUsers
                )
            }
        }

        // Row 3: Approved Users & Blocked Users
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricStatCard(
                    title = "Approved Users",
                    value = m.approvedUsers.toString(),
                    icon = Icons.Rounded.CheckCircle,
                    accentColor = AccentCyan,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToUsers
                )
                MetricStatCard(
                    title = "Blocked Users",
                    value = m.blockedUsers.toString(),
                    icon = Icons.Rounded.Block,
                    accentColor = AccentRose,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToUsers
                )
            }
        }

        // Row 4: Total Customers & Total Products
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricStatCard(
                    title = "Total Customers",
                    value = m.totalCustomers.toString(),
                    icon = Icons.Rounded.People,
                    accentColor = AccentPurple,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToCustomers
                )
                MetricStatCard(
                    title = "Total Products",
                    value = m.totalProducts.toString(),
                    icon = Icons.Rounded.Inventory2,
                    accentColor = AccentBlue,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToProducts
                )
            }
        }

        // Row 5: Total Invoices & Low-Stock Products
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricStatCard(
                    title = "Total Invoices",
                    value = m.totalInvoices.toString(),
                    icon = Icons.Rounded.ReceiptLong,
                    accentColor = AccentCyan,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToInvoices
                )
                MetricStatCard(
                    title = "Low-Stock Alerts",
                    value = m.lowStockProductsCount.toString(),
                    icon = Icons.Rounded.WarningAmber,
                    accentColor = AccentAmber,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToProducts
                )
            }
        }

        // Interactive Sales Trend Chart
        item {
            GlassCard(accentColor = AccentCyan, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Sales Trend",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                InteractiveSalesAreaChart(
                    points = m.recentSalesTrend,
                    currencySymbol = sym
                )
            }
        }

        // User Status Donut Breakdown
        item {
            GlassCard(accentColor = AccentPurple, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "User Account Distribution",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                UserStatusDonutChart(
                    approved = m.approvedUsers,
                    pending = m.pendingUsers,
                    blocked = m.blockedUsers
                )
            }
        }

        // Low-Stock Quick Watchlist
        if (m.lowStockProducts.isNotEmpty()) {
            item {
                GlassCard(accentColor = AccentAmber, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Low-Stock Products",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        StatusPill(text = "${m.lowStockProductsCount} ALERTS", color = AccentAmber)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    m.lowStockProducts.forEach { product ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.name, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                Text("SKU: ${product.sku}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            StatusPill(
                                text = "Qty: ${product.quantity}",
                                color = if (product.isOutOfStock) AccentRose else AccentAmber
                            )
                        }
                    }
                }
            }
        }
    }
}
