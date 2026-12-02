package com.billingpro.admin.presentation.audit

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.billingpro.admin.core.ui.theme.AccentCyan
import com.billingpro.admin.core.ui.theme.AccentPurple
import com.billingpro.admin.core.ui.theme.AccentRose
import com.billingpro.admin.core.ui.theme.TextPrimary
import com.billingpro.admin.core.ui.theme.TextSecondary
import com.billingpro.admin.models.AuditAction
import com.billingpro.admin.utils.DateUtils

@Composable
fun AuditLogsScreen(
    viewModel: AuditLogsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading) {
        LoadingStateView("Loading immutable audit trail...")
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        SearchInputBar(
            query = state.searchQuery,
            onQueryChange = viewModel::onSearchChange,
            placeholder = "Search audit logs by summary, admin email..."
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.selectedAction == null,
                onClick = { viewModel.onActionFilterChange(null) },
                label = { Text("All Actions") }
            )
            AuditAction.entries.forEach { action ->
                FilterChip(
                    selected = state.selectedAction == action,
                    onClick = { viewModel.onActionFilterChange(action) },
                    label = { Text(action.name.replace("_", " ")) }
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (state.logs.isEmpty()) {
            EmptyStateView(
                title = "No Audit Entries",
                subtitle = "Every critical Admin action is automatically recorded here and protected from tampering."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.logs, key = { it.id }) { log ->
                    val accent = when {
                        log.action.name.contains("DELETE") || log.action.name.contains("BLOCK") || log.action.name.contains("REJECT") -> AccentRose
                        log.action.name.contains("STOCK") || log.action.name.contains("RESTORE") -> AccentAmber
                        else -> AccentCyan
                    }
                    GlassCard(accentColor = accent) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatusPill(text = log.action.name.replace("_", " "), color = accent)
                            Text(DateUtils.formatDateTime(log.timestamp), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(log.summary, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "By: ${log.performedByEmail.ifBlank { log.performedByUid }} • Entity: ${log.entityType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentPurple
                        )
                    }
                }
            }
        }
    }
}
