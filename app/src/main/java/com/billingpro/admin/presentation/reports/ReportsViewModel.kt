package com.billingpro.admin.presentation.reports

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billingpro.admin.models.GlobalSettings
import com.billingpro.admin.models.ReportPeriod
import com.billingpro.admin.models.SalesReport
import com.billingpro.admin.repositories.ReportRepository
import com.billingpro.admin.repositories.SettingsRepository
import com.billingpro.admin.services.ReportExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class ReportsUiState(
    val period: ReportPeriod = ReportPeriod.MONTHLY,
    val report: SalesReport = SalesReport(),
    val settings: GlobalSettings = GlobalSettings(),
    val message: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val reportRepository: ReportRepository,
    settingsRepository: SettingsRepository,
    private val exporter: ReportExporter
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(ReportPeriod.MONTHLY)
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ReportsUiState> = combine(
        selectedPeriod.flatMapLatest { period -> reportRepository.observeSalesReport(period) },
        settingsRepository.observeGlobalSettings(),
        message
    ) { report, settings, msg ->
        ReportsUiState(report.period, report, settings, msg)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsUiState())

    fun selectPeriod(period: ReportPeriod) {
        selectedPeriod.value = period
    }

    fun exportCsvIntent(): Intent? {
        return try {
            val file = exporter.exportSalesReportCsv(uiState.value.report, uiState.value.settings)
            message.value = "Exported CSV report (${file.name})"
            exporter.buildShareCsvIntent(file)
        } catch (e: Exception) {
            message.value = e.localizedMessage ?: "CSV export failed."
            null
        }
    }
}
