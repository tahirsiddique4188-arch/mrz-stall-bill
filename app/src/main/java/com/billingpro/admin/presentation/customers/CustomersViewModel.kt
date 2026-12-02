package com.billingpro.admin.presentation.customers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billingpro.admin.core.result.AppResult
import com.billingpro.admin.domain.validator.InputValidators
import com.billingpro.admin.models.Customer
import com.billingpro.admin.models.Invoice
import com.billingpro.admin.repositories.CustomerRepository
import com.billingpro.admin.repositories.InvoiceRepository
import com.billingpro.admin.repositories.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CustomersUiState(
    val customers: List<Customer> = emptyList(),
    val allInvoices: List<Invoice> = emptyList(),
    val searchQuery: String = "",
    val currencySymbol: String = "₹",
    val message: String? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class CustomersViewModel @Inject constructor(
    private val customerRepository: CustomerRepository,
    invoiceRepository: InvoiceRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<CustomersUiState> = combine(
        customerRepository.observeCustomers(),
        invoiceRepository.observeInvoices(),
        settingsRepository.observeGlobalSettings(),
        searchQuery,
        message
    ) { customers, invoices, settings, query, msg ->
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) customers else customers.filter {
            it.name.lowercase().contains(q) ||
                it.phone.lowercase().contains(q) ||
                it.email.lowercase().contains(q)
        }
        CustomersUiState(
            customers = filtered,
            allInvoices = invoices,
            searchQuery = query,
            currencySymbol = settings.currencySymbol.ifBlank { "₹" },
            message = msg,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CustomersUiState())

    fun onSearchChange(q: String) {
        searchQuery.value = q
    }

    fun saveCustomer(
        existing: Customer?,
        name: String,
        phone: String,
        email: String,
        address: String,
        gstNumber: String
    ): String? {
        val check = InputValidators.validateCustomer(name, phone, email)
        if (!check.isValid) return check.errorMessage

        val model = (existing ?: Customer()).copy(
            name = name.trim(),
            phone = phone.trim(),
            email = email.trim(),
            address = address.trim(),
            gstNumber = gstNumber.trim()
        )
        viewModelScope.launch {
            when (val res = customerRepository.saveCustomer(model, isNew = existing == null)) {
                is AppResult.Success -> message.value = "Saved customer ${model.name}"
                is AppResult.Error -> message.value = res.message
            }
        }
        return null
    }

    fun deleteCustomer(customer: Customer) {
        viewModelScope.launch {
            when (val res = customerRepository.deleteCustomer(customer)) {
                is AppResult.Success -> message.value = "Deleted customer ${customer.name}"
                is AppResult.Error -> message.value = res.message
            }
        }
    }
}
