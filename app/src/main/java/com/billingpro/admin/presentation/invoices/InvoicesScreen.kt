package com.billingpro.admin.presentation.invoices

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billingpro.admin.core.ui.components.EmptyStateView
import com.billingpro.admin.core.ui.components.GlassCard
import com.billingpro.admin.core.ui.components.LoadingStateView
import com.billingpro.admin.core.ui.components.SearchInputBar
import com.billingpro.admin.core.ui.components.StatusPill
import com.billingpro.admin.core.ui.theme.AccentAmber
import com.billingpro.admin.core.ui.theme.AccentBlue
import com.billingpro.admin.core.ui.theme.AccentCyan
import com.billingpro.admin.core.ui.theme.AccentGreen
import com.billingpro.admin.core.ui.theme.AccentRose
import com.billingpro.admin.core.ui.theme.TextPrimary
import com.billingpro.admin.core.ui.theme.TextSecondary
import com.billingpro.admin.models.Invoice
import com.billingpro.admin.models.PaymentStatus
import com.billingpro.admin.utils.CurrencyFormatter
import com.billingpro.admin.utils.DateUtils

@Composable
fun InvoicesScreen(
    viewModel: InvoicesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var detailInvoice by remember { mutableStateOf<Invoice?>(null) }
    var deletingInvoice by remember { mutableStateOf<Invoice?>(null) }
    var deleteReason by remember { mutableStateOf("") }

    if (state.isLoading) {
        LoadingStateView("Loading invoices...")
        return
    }

    val sym = state.settings.currencySymbol.ifBlank { "₹" }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        SearchInputBar(
            query = state.searchQuery,
            onQueryChange = viewModel::onSearchChange,
            placeholder = "Search invoice #, customer name, phone..."
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InvoiceDateFilter.entries.forEach { df ->
                FilterChip(
                    selected = state.dateFilter == df,
                    onClick = { viewModel.onDateFilterChange(df) },
                    label = { Text(df.label) }
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.statusFilter == null,
                onClick = { viewModel.onStatusFilterChange(null) },
                label = { Text("All Status") }
            )
            PaymentStatus.entries.forEach { st ->
                FilterChip(
                    selected = state.statusFilter == st,
                    onClick = { viewModel.onStatusFilterChange(st) },
                    label = { Text(st.name) }
                )
            }
        }

        if (!state.message.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(state.message.orEmpty(), style = MaterialTheme.typography.labelMedium, color = AccentCyan)
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (state.invoices.isEmpty()) {
            EmptyStateView(
                title = "No Invoices Found",
                subtitle = "Structured invoice records from Firebase Realtime Database will appear here."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.invoices, key = { it.id }) { invoice ->
                    val statusColor = paymentStatusColor(invoice.paymentStatus)
                    GlassCard(accentColor = statusColor, onClick = { detailInvoice = invoice }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("#${invoice.invoiceNumber}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(invoice.customerName, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text(DateUtils.formatDate(invoice.createdAt), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(CurrencyFormatter.format(invoice.grandTotal, sym), style = MaterialTheme.typography.titleMedium, color = AccentCyan)
                                StatusPill(text = invoice.paymentStatus.name, color = statusColor)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Paid: ${CurrencyFormatter.format(invoice.paidAmount, sym)}  •  Due: ${CurrencyFormatter.format(invoice.dueAmount, sym)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (invoice.dueAmount > 0) AccentRose else AccentGreen
                            )
                            Row {
                                IconButton(onClick = {
                                    viewModel.generatePdfShareIntent(invoice)?.let { intent ->
                                        context.startActivity(Intent.createChooser(intent, "Share Invoice PDF"))
                                    }
                                }) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Generate PDF", tint = AccentBlue)
                                }
                                IconButton(onClick = { deleteReason = ""; deletingInvoice = invoice }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Invoice", tint = AccentRose)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    detailInvoice?.let { inv ->
        AlertDialog(
            onDismissRequest = { detailInvoice = null },
            title = { Text("Invoice #${inv.invoiceNumber}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Customer: ${inv.customerName}", style = MaterialTheme.typography.titleMedium)
                    if (inv.customerPhone.isNotBlank()) Text("Phone: ${inv.customerPhone}")
                    if (inv.customerAddress.isNotBlank()) Text("Address: ${inv.customerAddress}")
                    Text("Date: ${DateUtils.formatDateTime(inv.createdAt)}")
                    Text("Status: ${inv.paymentStatus.name}")

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Text("Purchased Products (${inv.items.size})", style = MaterialTheme.typography.titleMedium)
                    inv.items.forEach { item ->
                        Text("${item.productName} x${item.quantity} @ ${CurrencyFormatter.format(item.unitPrice, sym)} = ${CurrencyFormatter.format(item.lineTotal, sym)}")
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Text("Subtotal: ${CurrencyFormatter.format(inv.subtotal, sym)}")
                    Text("Discount: -${CurrencyFormatter.format(inv.discountAmount, sym)}")
                    Text("Tax: ${CurrencyFormatter.format(inv.taxAmount, sym)}")
                    Text("Grand Total: ${CurrencyFormatter.format(inv.grandTotal, sym)}", style = MaterialTheme.typography.titleMedium)
                    Text("Paid: ${CurrencyFormatter.format(inv.paidAmount, sym)}", color = AccentGreen)
                    Text("Due: ${CurrencyFormatter.format(inv.dueAmount, sym)}", color = AccentRose)

                    if (inv.payments.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Text("Payment History", style = MaterialTheme.typography.titleMedium)
                        inv.payments.forEach { pay ->
                            Text("${DateUtils.formatDate(pay.paidAt)} • ${pay.method} • ${CurrencyFormatter.format(pay.amount, sym)}")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.generatePdfShareIntent(inv)?.let { intent ->
                        context.startActivity(Intent.createChooser(intent, "Share Invoice PDF"))
                    }
                }) { Text("Download PDF") }
            },
            dismissButton = {
                TextButton(onClick = { detailInvoice = null }) { Text("Close") }
            }
        )
    }

    deletingInvoice?.let { inv ->
        AlertDialog(
            onDismissRequest = { deletingInvoice = null },
            title = { Text("Delete Invoice #${inv.invoiceNumber}?") },
            text = {
                Column {
                    Text("Deleting this invoice is permanent and will be logged in the immutable audit trail.")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = deleteReason,
                        onValueChange = { deleteReason = it },
                        label = { Text("Deletion Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteInvoice(inv, deleteReason); deletingInvoice = null },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRose)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingInvoice = null }) { Text("Cancel") }
            }
        )
    }
}

private fun paymentStatusColor(status: PaymentStatus): Color = when (status) {
    PaymentStatus.PAID -> AccentGreen
    PaymentStatus.PARTIAL -> AccentAmber
    PaymentStatus.UNPAID -> AccentRose
    PaymentStatus.OVERDUE -> AccentRose
}
