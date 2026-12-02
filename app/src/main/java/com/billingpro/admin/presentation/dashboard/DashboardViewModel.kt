package com.billingpro.admin.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billingpro.admin.models.DashboardMetrics
import com.billingpro.admin.models.GlobalSettings
import com.billingpro.admin.repositories.DashboardRepository
import com.billingpro.admin.repositories.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val metrics: DashboardMetrics = DashboardMetrics(),
    val currencySymbol: String = "₹",
    val businessName: String = "Billing Pro Admin"
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    dashboardRepository: DashboardRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        dashboardRepository.observeDashboardMetrics(),
        settingsRepository.observeGlobalSettings()
    ) { metrics, settings: GlobalSettings ->
        DashboardUiState(
            isLoading = false,
            metrics = metrics,
            currencySymbol = settings.currencySymbol.ifBlank { "₹" },
            businessName = settings.businessName.ifBlank { "Billing Pro Admin" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())
}
