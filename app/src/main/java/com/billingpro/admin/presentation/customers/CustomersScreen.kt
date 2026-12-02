package com.billingpro.admin.presentation.customers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billingpro.admin.core.ui.components.EmptyStateView
import com.billingpro.admin.core.ui.components.GlassCard
import com.billingpro.admin.core.ui.components.LoadingStateView
import com.billingpro.admin.core.ui.components.SearchInputBar
import com.billingpro.admin.core.ui.components.StatusPill
import com.billingpro.admin.core.ui.theme.AccentBlue
import com.billingpro.admin.core.ui.theme.AccentCyan
import com.billingpro.admin.core.ui.theme.AccentGreen
import com.billingpro.admin.core.ui.theme.AccentPurple
import com.billingpro.admin.core.ui.theme.AccentRose
import com.billingpro.admin.core.ui.theme.TextPrimary
import com.billingpro.admin.core.ui.theme.TextSecondary
import com.billingpro.admin.models.Customer
import com.billingpro.admin.utils.CurrencyFormatter
import com.billingpro.admin.utils.DateUtils

@Composable
fun CustomersScreen(
    viewModel: CustomersViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var detailCustomer by remember { mutableStateOf<Customer?>(null) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var deletingCustomer by remember { mutableStateOf<Customer?>(null) }

    if (state.isLoading) {
        LoadingStateView("Loading customers...")
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            SearchInputBar(
                query = state.searchQuery,
                onQueryChange = viewModel::onSearchChange,
                placeholder = "Search customers by name, phone, email..."
            )
            if (!state.message.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(state.message.orEmpty(), style = MaterialTheme.typography.labelMedium, color = AccentCyan)
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (state.customers.isEmpty()) {
                EmptyStateView(
                    title = "No Customers Yet",
                    subtitle = "Add a customer record or sync existing customer accounts from Firebase.",
                    actionLabel = "Add Customer",
                    onAction = { editingCustomer = null; showFormDialog = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(state.customers, key = { it.id }) { customer ->
                        val custInvoices = state.allInvoices.filter { it.customerId == customer.id }
                        val liveDue = if (custInvoices.isNotEmpty()) {
                            custInvoices.sumOf { it.dueAmount }
                        } else {
                            customer.outstandingDue
                        }
                        GlassCard(
                            accentColor = if (liveDue > 0) AccentRose else AccentPurple,
                            onClick = { detailCustomer = customer }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(customer.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(customer.phone, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    if (customer.email.isNotBlank()) {
                                        Text(customer.email, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    StatusPill(
                                        text = "Due: ${CurrencyFormatter.format(liveDue, state.currencySymbol)}",
                                        color = if (liveDue > 0) AccentRose else AccentGreen
                                    )
                                    Row {
                                        IconButton(onClick = { editingCustomer = customer; showFormDialog = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = AccentCyan)
                                        }
                                        IconButton(onClick = { deletingCustomer = customer }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = AccentRose)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editingCustomer = null; showFormDialog = true },
            containerColor = AccentBlue,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add Customer", tint = TextPrimary)
        }
    }

    detailCustomer?.let { customer ->
        val history = state.allInvoices.filter { it.customerId == customer.id }
        AlertDialog(
            onDismissRequest = { detailCustomer = null },
            title = { Text(customer.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Phone: ${customer.phone}")
                    if (customer.email.isNotBlank()) Text("Email: ${customer.email}")
                    if (customer.address.isNotBlank()) Text("Address: ${customer.address}")
                    if (customer.gstNumber.isNotBlank()) Text("Tax / GST: ${customer.gstNumber}")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Purchase History (${history.size} invoices)", style = MaterialTheme.typography.titleMedium)
                    if (history.isEmpty()) {
                        Text("No invoices linked to this customer yet.", color = TextSecondary)
                    } else {
                        history.take(8).forEach { inv ->
                            Text(
                                text = "#${inv.invoiceNumber} • ${DateUtils.formatDate(inv.createdAt)} • " +
                                    "${CurrencyFormatter.format(inv.grandTotal, state.currencySymbol)} (${inv.paymentStatus.name})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detailCustomer = null }) { Text("Close") }
            }
        )
    }

    if (showFormDialog) {
        CustomerFormDialog(
            existing = editingCustomer,
            onDismiss = { showFormDialog = false },
            onSave = { name, phone, email, address, gst ->
                val error = viewModel.saveCustomer(editingCustomer, name, phone, email, address, gst)
                if (error == null) showFormDialog = false
                error
            }
        )
    }

    deletingCustomer?.let { customer ->
        AlertDialog(
            onDismissRequest = { deletingCustomer = null },
            title = { Text("Delete Customer?") },
            text = { Text("Permanently remove ${customer.name} (${customer.phone})? This action is recorded in audit logs.") },
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteCustomer(customer); deletingCustomer = null },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRose)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingCustomer = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CustomerFormDialog(
    existing: Customer?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> String?
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
    var email by remember { mutableStateOf(existing?.email.orEmpty()) }
    var address by remember { mutableStateOf(existing?.address.orEmpty()) }
    var gst by remember { mutableStateOf(existing?.gstNumber.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Customer" else "Edit Customer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number *") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") })
                OutlinedTextField(value = gst, onValueChange = { gst = it }, label = { Text("GST / Tax ID") }, singleLine = true)
                if (!error.isNullOrBlank()) {
                    Text(error.orEmpty(), color = AccentRose, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = { error = onSave(name, phone, email, address, gst) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
