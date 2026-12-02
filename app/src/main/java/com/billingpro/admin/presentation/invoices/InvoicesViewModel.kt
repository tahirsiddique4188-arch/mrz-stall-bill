package com.billingpro.admin.presentation.invoices

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billingpro.admin.core.result.AppResult
import com.billingpro.admin.models.GlobalSettings
import com.billingpro.admin.models.Invoice
import com.billingpro.admin.models.PaymentStatus
import com.billingpro.admin.repositories.InvoiceRepository
import com.billingpro.admin.repositories.SettingsRepository
import com.billingpro.admin.services.InvoicePdfGenerator
import com.billingpro.admin.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class InvoiceDateFilter(val label: String) {
    ALL("All Dates"),
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month")
}

data class InvoicesUiState(
    val invoices: List<Invoice> = emptyList(),
    val settings: GlobalSettings = GlobalSettings(),
    val searchQuery: String = "",
    val statusFilter: PaymentStatus? = null,
    val dateFilter: InvoiceDateFilter = InvoiceDateFilter.ALL,
    val message: String? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class InvoicesViewModel @Inject constructor(
    private val invoiceRepository: InvoiceRepository,
    settingsRepository: SettingsRepository,
    private val pdfGenerator: InvoicePdfGenerator
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val statusFilter = MutableStateFlow<PaymentStatus?>(null)
    private val dateFilter = MutableStateFlow(InvoiceDateFilter.ALL)
    private val message = MutableStateFlow<String?>(null)

    private val filters = combine(searchQuery, statusFilter, dateFilter, message) { q, st, dt, msg ->
        FilterParams(q, st, dt, msg)
    }

    val uiState: StateFlow<InvoicesUiState> = combine(
        invoiceRepository.observeInvoices(),
        settingsRepository.observeGlobalSettings(),
        filters
    ) { invoices, settings, f ->
        val minTs = when (f.dateFilter) {
            InvoiceDateFilter.ALL -> 0L
            InvoiceDateFilter.TODAY -> DateUtils.startOfToday()
            InvoiceDateFilter.THIS_WEEK -> DateUtils.startOfWeek()
            InvoiceDateFilter.THIS_MONTH -> DateUtils.startOfMonth()
        }
        val q = f.query.trim().lowercase()
        val filtered = invoices.filter { inv ->
            val matchesStatus = f.status == null || inv.paymentStatus == f.status
            val matchesDate = inv.createdAt >= minTs
            val matchesQ = q.isEmpty() ||
                inv.invoiceNumber.lowercase().contains(q) ||
                inv.customerName.lowercase().contains(q) ||
                inv.customerPhone.lowercase().contains(q)
            matchesStatus && matchesDate && matchesQ
        }
        InvoicesUiState(
            invoices = filtered,
            settings = settings,
            searchQuery = f.query,
            statusFilter = f.status,
            dateFilter = f.dateFilter,
            message = f.message,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InvoicesUiState())

    fun onSearchChange(q: String) { searchQuery.value = q }
    fun onStatusFilterChange(status: PaymentStatus?) { statusFilter.value = status }
    fun onDateFilterChange(filter: InvoiceDateFilter) { dateFilter.value = filter }

    fun generatePdfShareIntent(invoice: Invoice): Intent? {
        return try {
            val file = pdfGenerator.generateInvoicePdf(invoice, uiState.value.settings)
            message.value = "Generated on-demand PDF for #${invoice.invoiceNumber}"
            pdfGenerator.buildShareIntent(file)
        } catch (e: Exception) {
            message.value = e.localizedMessage ?: "Failed to generate invoice PDF."
            null
        }
    }

    fun deleteInvoice(invoice: Invoice, reason: String) {
        viewModelScope.launch {
            when (val res = invoiceRepository.deleteInvoice(invoice, reason)) {
                is AppResult.Success -> message.value = "Deleted invoice #${invoice.invoiceNumber} (audit recorded)"
                is AppResult.Error -> message.value = res.message
            }
        }
    }

    private data class FilterParams(
        val query: String,
        val status: PaymentStatus?,
        val dateFilter: InvoiceDateFilter,
        val message: String?
    )
}
