package com.billingpro.admin.presentation.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billingpro.admin.core.result.AppResult
import com.billingpro.admin.domain.validator.InputValidators
import com.billingpro.admin.models.Product
import com.billingpro.admin.models.StockAdjustment
import com.billingpro.admin.models.StockAdjustmentType
import com.billingpro.admin.repositories.ProductRepository
import com.billingpro.admin.repositories.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProductsUiState(
    val products: List<Product> = emptyList(),
    val stockAdjustments: List<StockAdjustment> = emptyList(),
    val categories: List<String> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String? = null,
    val lowStockOnly: Boolean = false,
    val currencySymbol: String = "₹",
    val message: String? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class ProductsViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<String?>(null)
    private val lowStockOnly = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private val filterFlow = combine(searchQuery, selectedCategory, lowStockOnly, message) { q, cat, low, msg ->
        FilterParams(q, cat, low, msg)
    }

    val uiState: StateFlow<ProductsUiState> = combine(
        productRepository.observeProducts(),
        productRepository.observeStockAdjustments(),
        settingsRepository.observeGlobalSettings(),
        filterFlow
    ) { products, adjustments, settings, f ->
        val categories = products.map { it.category }.distinct().sorted()
        val q = f.query.trim().lowercase()
        val filtered = products.filter { p ->
            val matchesCat = f.category == null || p.category.equals(f.category, ignoreCase = true)
            val matchesLow = !f.lowStockOnly || p.isLowStock
            val matchesQ = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.sku.lowercase().contains(q) ||
                p.category.lowercase().contains(q)
            matchesCat && matchesLow && matchesQ
        }
        ProductsUiState(
            products = filtered,
            stockAdjustments = adjustments,
            categories = categories,
            searchQuery = f.query,
            selectedCategory = f.category,
            lowStockOnly = f.lowStockOnly,
            currencySymbol = settings.currencySymbol.ifBlank { "₹" },
            message = f.message,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProductsUiState())

    fun onSearchChange(q: String) { searchQuery.value = q }
    fun onCategoryChange(cat: String?) { selectedCategory.value = cat }
    fun onToggleLowStock() { lowStockOnly.value = !lowStockOnly.value }

    fun saveProduct(
        existing: Product?,
        name: String,
        sku: String,
        category: String,
        unit: String,
        purchasePrice: String,
        sellingPrice: String,
        quantity: String,
        lowStockThreshold: String
    ): String? {
        val check = InputValidators.validateProduct(name, sku, purchasePrice, sellingPrice, quantity, lowStockThreshold)
        if (!check.isValid) return check.errorMessage

        val product = (existing ?: Product()).copy(
            name = name.trim(),
            sku = sku.trim().uppercase(),
            category = category.trim().ifBlank { "General" },
            unit = unit.trim().ifBlank { "pcs" },
            purchasePrice = purchasePrice.toDouble(),
            sellingPrice = sellingPrice.toDouble(),
            quantity = quantity.toInt(),
            lowStockThreshold = lowStockThreshold.toInt()
        )
        viewModelScope.launch {
            when (val res = productRepository.saveProduct(product, isNew = existing == null)) {
                is AppResult.Success -> message.value = "Saved product ${product.name}"
                is AppResult.Error -> message.value = res.message
            }
        }
        return null
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            when (val res = productRepository.deleteProduct(product)) {
                is AppResult.Success -> message.value = "Deleted product ${product.name}"
                is AppResult.Error -> message.value = res.message
            }
        }
    }

    fun adjustStock(
        product: Product,
        type: StockAdjustmentType,
        deltaInput: String,
        reason: String
    ): String? {
        val raw = deltaInput.toIntOrNull() ?: return "Enter a valid integer quantity."
        val signedDelta = when (type) {
            StockAdjustmentType.STOCK_IN -> kotlin.math.abs(raw)
            StockAdjustmentType.STOCK_OUT -> -kotlin.math.abs(raw)
            StockAdjustmentType.CORRECTION -> raw
        }
        val check = InputValidators.validateStockAdjustment(product.quantity, signedDelta, reason)
        if (!check.isValid) return check.errorMessage

        viewModelScope.launch {
            when (val res = productRepository.adjustStock(product, type, signedDelta, reason.trim())) {
                is AppResult.Success -> message.value = "Stock adjusted for ${product.name}"
                is AppResult.Error -> message.value = res.message
            }
        }
        return null
    }

    private data class FilterParams(
        val query: String,
        val category: String?,
        val lowStockOnly: Boolean,
        val message: String?
    )
}
