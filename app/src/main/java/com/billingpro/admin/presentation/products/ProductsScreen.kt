package com.billingpro.admin.presentation.products

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.billingpro.admin.core.ui.theme.AccentAmber
import com.billingpro.admin.core.ui.theme.AccentBlue
import com.billingpro.admin.core.ui.theme.AccentCyan
import com.billingpro.admin.core.ui.theme.AccentGreen
import com.billingpro.admin.core.ui.theme.AccentRose
import com.billingpro.admin.core.ui.theme.NavySurface
import com.billingpro.admin.core.ui.theme.TextPrimary
import com.billingpro.admin.core.ui.theme.TextSecondary
import com.billingpro.admin.models.Product
import com.billingpro.admin.models.StockAdjustmentType
import com.billingpro.admin.utils.CurrencyFormatter
import com.billingpro.admin.utils.DateUtils

@Composable
fun ProductsScreen(
    viewModel: ProductsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by remember { mutableIntStateOf(0) }
    var showProductForm by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var adjustingProduct by remember { mutableStateOf<Product?>(null) }
    var deletingProduct by remember { mutableStateOf<Product?>(null) }

    if (state.isLoading) {
        LoadingStateView("Loading products & stock...")
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(selectedTabIndex = activeTab, containerColor = NavySurface) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Inventory (${state.products.size})") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Stock History (${state.stockAdjustments.size})") })
            }

            if (activeTab == 0) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    SearchInputBar(
                        query = state.searchQuery,
                        onQueryChange = viewModel::onSearchChange,
                        placeholder = "Search product name, SKU, category..."
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.lowStockOnly,
                            onClick = viewModel::onToggleLowStock,
                            label = { Text("Low Stock") }
                        )
                        FilterChip(
                            selected = state.selectedCategory == null,
                            onClick = { viewModel.onCategoryChange(null) },
                            label = { Text("All Categories") }
                        )
                        state.categories.forEach { cat ->
                            FilterChip(
                                selected = state.selectedCategory == cat,
                                onClick = { viewModel.onCategoryChange(cat) },
                                label = { Text(cat) }
                            )
                        }
                    }

                    if (!state.message.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(state.message.orEmpty(), style = MaterialTheme.typography.labelMedium, color = AccentCyan)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    if (state.products.isEmpty()) {
                        EmptyStateView(
                            title = "No Products Found",
                            subtitle = "Add products to manage inventory, pricing, and low-stock alerts.",
                            actionLabel = "Add Product",
                            onAction = { editingProduct = null; showProductForm = true }
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 84.dp)
                        ) {
                            items(state.products, key = { it.id }) { product ->
                                val stockColor = when {
                                    product.isOutOfStock -> AccentRose
                                    product.isLowStock -> AccentAmber
                                    else -> AccentGreen
                                }
                                GlassCard(accentColor = stockColor) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(product.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text("SKU: ${product.sku} • ${product.category}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Buy: ${CurrencyFormatter.format(product.purchasePrice, state.currencySymbol)}  |  Sell: ${CurrencyFormatter.format(product.sellingPrice, state.currencySymbol)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = AccentCyan
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            StatusPill(text = "${product.quantity} ${product.unit}", color = stockColor)
                                            Row {
                                                IconButton(onClick = { adjustingProduct = product }) {
                                                    Icon(Icons.Rounded.Tune, contentDescription = "Adjust Stock", tint = AccentAmber)
                                                }
                                                IconButton(onClick = { editingProduct = product; showProductForm = true }) {
                                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = AccentCyan)
                                                }
                                                IconButton(onClick = { deletingProduct = product }) {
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
            } else {
                if (state.stockAdjustments.isEmpty()) {
                    EmptyStateView(
                        title = "No Stock Adjustments Yet",
                        subtitle = "Stock-in, stock-out, and manual inventory corrections will appear here."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.stockAdjustments, key = { it.id }) { adj ->
                            val isPositive = adj.quantityDelta >= 0
                            GlassCard(accentColor = if (isPositive) AccentGreen else AccentRose) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(adj.productName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    StatusPill(
                                        text = "${if (isPositive) "+" else ""}${adj.quantityDelta}",
                                        color = if (isPositive) AccentGreen else AccentRose
                                    )
                                }
                                Text("${adj.type.name} • ${adj.previousQuantity} -> ${adj.newQuantity}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("Reason: ${adj.reason}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text("${DateUtils.formatDateTime(adj.timestamp)} • ${adj.performedByEmail}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        if (activeTab == 0) {
            FloatingActionButton(
                onClick = { editingProduct = null; showProductForm = true },
                containerColor = AccentBlue,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Product", tint = TextPrimary)
            }
        }
    }

    if (showProductForm) {
        ProductFormDialog(
            existing = editingProduct,
            onDismiss = { showProductForm = false },
            onSave = { name, sku, cat, unit, buy, sell, qty, threshold ->
                val err = viewModel.saveProduct(editingProduct, name, sku, cat, unit, buy, sell, qty, threshold)
                if (err == null) showProductForm = false
                err
            }
        )
    }

    adjustingProduct?.let { product ->
        StockAdjustDialog(
            product = product,
            onDismiss = { adjustingProduct = null },
            onSubmit = { type, delta, reason ->
                val err = viewModel.adjustStock(product, type, delta, reason)
                if (err == null) adjustingProduct = null
                err
            }
        )
    }

    deletingProduct?.let { product ->
        AlertDialog(
            onDismissRequest = { deletingProduct = null },
            title = { Text("Delete Product?") },
            text = { Text("Delete ${product.name} (SKU: ${product.sku})? This action is recorded in audit logs.") },
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteProduct(product); deletingProduct = null },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRose)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingProduct = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProductFormDialog(
    existing: Product?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String) -> String?
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var sku by remember { mutableStateOf(existing?.sku.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "General") }
    var unit by remember { mutableStateOf(existing?.unit ?: "pcs") }
    var buyPrice by remember { mutableStateOf(existing?.purchasePrice?.toString().orEmpty()) }
    var sellPrice by remember { mutableStateOf(existing?.sellingPrice?.toString().orEmpty()) }
    var qty by remember { mutableStateOf(existing?.quantity?.toString() ?: "0") }
    var threshold by remember { mutableStateOf(existing?.lowStockThreshold?.toString() ?: "5") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Product" else "Edit Product") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name *") }, singleLine = true)
                OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU *") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (pcs, kg, box)") }, singleLine = true)
                OutlinedTextField(value = buyPrice, onValueChange = { buyPrice = it }, label = { Text("Purchase Price *") }, singleLine = true)
                OutlinedTextField(value = sellPrice, onValueChange = { sellPrice = it }, label = { Text("Selling Price *") }, singleLine = true)
                OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Available Quantity *") }, singleLine = true)
                OutlinedTextField(value = threshold, onValueChange = { threshold = it }, label = { Text("Low-Stock Alert Threshold *") }, singleLine = true)
                if (!error.isNullOrBlank()) {
                    Text(error.orEmpty(), color = AccentRose)
                }
            }
        },
        confirmButton = {
            Button(onClick = { error = onSave(name, sku, category, unit, buyPrice, sellPrice, qty, threshold) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun StockAdjustDialog(
    product: Product,
    onDismiss: () -> Unit,
    onSubmit: (StockAdjustmentType, String, String) -> String?
) {
    var type by remember { mutableStateOf(StockAdjustmentType.STOCK_IN) }
    var qtyInput by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adjust Stock: ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Current Available: ${product.quantity} ${product.unit}", color = AccentCyan)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StockAdjustmentType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.name.replace("_", " ")) }
                        )
                    }
                }
                OutlinedTextField(value = qtyInput, onValueChange = { qtyInput = it }, label = { Text("Quantity") }, singleLine = true)
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason *") }, singleLine = true)
                if (!error.isNullOrBlank()) {
                    Text(error.orEmpty(), color = AccentRose)
                }
            }
        },
        confirmButton = {
            Button(onClick = { error = onSubmit(type, qtyInput, reason) }) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
