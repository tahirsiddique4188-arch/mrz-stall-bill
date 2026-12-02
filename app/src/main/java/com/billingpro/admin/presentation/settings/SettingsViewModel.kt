package com.billingpro.admin.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billingpro.admin.core.result.AppResult
import com.billingpro.admin.domain.validator.InputValidators
import com.billingpro.admin.models.GlobalSettings
import com.billingpro.admin.repositories.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: GlobalSettings = GlobalSettings(),
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val isSaving: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)
    private val isError = MutableStateFlow(false)
    private val isSaving = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.observeGlobalSettings(),
        statusMessage,
        isError,
        isSaving
    ) { settings, msg, err, saving ->
        SettingsUiState(settings, msg, err, saving)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun saveSettings(
        businessName: String,
        businessAddress: String,
        businessLogoUrl: String,
        whatsappNumber: String,
        callNumber: String,
        currencyCode: String,
        currencySymbol: String,
        defaultTaxPercent: String,
        invoicePrefix: String
    ) {
        val check = InputValidators.validateGlobalSettings(
            businessName, whatsappNumber, callNumber, currencyCode, currencySymbol
        )
        if (!check.isValid) {
            isError.value = true
            statusMessage.value = check.errorMessage
            return
        }

        val tax = defaultTaxPercent.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0
        val updated = uiState.value.settings.copy(
            businessName = businessName.trim(),
            businessAddress = businessAddress.trim(),
            businessLogoUrl = businessLogoUrl.trim(),
            whatsappNumber = whatsappNumber.trim(),
            callNumber = callNumber.trim(),
            currencyCode = currencyCode.trim().uppercase().ifBlank { "INR" },
            currencySymbol = currencySymbol.trim().ifBlank { "₹" },
            defaultTaxPercent = tax,
            invoicePrefix = invoicePrefix.trim().uppercase().ifBlank { "INV" }
        )

        viewModelScope.launch {
            isSaving.value = true
            when (val res = settingsRepository.saveGlobalSettings(updated)) {
                is AppResult.Success -> {
                    isError.value = false
                    statusMessage.value = "Global settings saved & synced to Firebase."
                }
                is AppResult.Error -> {
                    isError.value = true
                    statusMessage.value = res.message
                }
            }
            isSaving.value = false
        }
    }
}
