package com.billingpro.admin.presentation.audit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billingpro.admin.models.AuditAction
import com.billingpro.admin.models.AuditLog
import com.billingpro.admin.repositories.AuditLogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AuditLogsUiState(
    val logs: List<AuditLog> = emptyList(),
    val searchQuery: String = "",
    val selectedAction: AuditAction? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class AuditLogsViewModel @Inject constructor(
    auditLogRepository: AuditLogRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedAction = MutableStateFlow<AuditAction?>(null)

    val uiState: StateFlow<AuditLogsUiState> = combine(
        auditLogRepository.observeAuditLogs(),
        searchQuery,
        selectedAction
    ) { logs, query, action ->
        val q = query.trim().lowercase()
        val filtered = logs.filter { log ->
            val matchesAction = action == null || log.action == action
            val matchesQ = q.isEmpty() ||
                log.summary.lowercase().contains(q) ||
                log.performedByEmail.lowercase().contains(q) ||
                log.entityType.lowercase().contains(q)
            matchesAction && matchesQ
        }
        AuditLogsUiState(filtered, query, action, isLoading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AuditLogsUiState())

    fun onSearchChange(q: String) { searchQuery.value = q }
    fun onActionFilterChange(action: AuditAction?) { selectedAction.value = action }
}
