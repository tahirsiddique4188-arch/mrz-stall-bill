package com.billingpro.admin.presentation.users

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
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
import com.billingpro.admin.core.ui.theme.AccentPurple
import com.billingpro.admin.core.ui.theme.AccentRose
import com.billingpro.admin.core.ui.theme.TextPrimary
import com.billingpro.admin.core.ui.theme.TextSecondary
import com.billingpro.admin.models.AppUser
import com.billingpro.admin.models.UserStatus
import com.billingpro.admin.utils.DateUtils

@Composable
fun UsersScreen(
    viewModel: UsersViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedUser by remember { mutableStateOf<AppUser?>(null) }
    var pendingAction by remember { mutableStateOf<Pair<AppUser, UserStatus>?>(null) }
    var actionReason by remember { mutableStateOf("") }

    if (state.isLoading) {
        LoadingStateView("Loading registered users...")
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        SearchInputBar(
            query = state.searchQuery,
            onQueryChange = viewModel::onSearchChange,
            placeholder = "Search users by name, email, phone..."
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.selectedFilter == null,
                onClick = { viewModel.onFilterChange(null) },
                label = { Text("All") }
            )
            UserStatus.entries.forEach { status ->
                FilterChip(
                    selected = state.selectedFilter == status,
                    onClick = { viewModel.onFilterChange(status) },
                    label = { Text(status.name) }
                )
            }
        }

        if (!state.statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = state.statusMessage.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = AccentCyan
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (state.users.isEmpty()) {
            EmptyStateView(
                title = "No Registered Users Found",
                subtitle = "Users who register via the Billing Pro User apps will appear here for approval and governance."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.users, key = { it.uid }) { user ->
                    UserCard(
                        user = user,
                        onClick = { selectedUser = user },
                        onAction = { targetStatus ->
                            actionReason = ""
                            pendingAction = user to targetStatus
                        }
                    )
                }
            }
        }
    }

    selectedUser?.let { user ->
        AlertDialog(
            onDismissRequest = { selectedUser = null },
            title = { Text(user.fullName.ifBlank { "User Profile" }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Email: ${user.email}")
                    Text("Phone: ${user.phone.ifBlank { "Not provided" }}")
                    Text("Business: ${user.businessName.ifBlank { "Not provided" }}")
                    Text("Status: ${user.status.name}")
                    if (user.statusReason.isNotBlank()) {
                        Text("Reason: ${user.statusReason}")
                    }
                    Text("Platform: ${user.devicePlatform}")
                    Text("Registered: ${DateUtils.formatDateTime(user.registeredAt)}")
                    Text("Last Active: ${DateUtils.formatDateTime(user.lastActiveAt)}")
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedUser = null }) { Text("Close") }
            }
        )
    }

    pendingAction?.let { (user, targetStatus) ->
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = { Text("Confirm ${targetStatus.name}") },
            text = {
                Column {
                    Text("Change ${user.fullName.ifBlank { user.email }} status to ${targetStatus.name}?")
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = actionReason,
                        onValueChange = { actionReason = it },
                        label = { Text("Audit Reason (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.changeStatus(user, targetStatus, actionReason)
                        pendingAction = null
                    }
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { pendingAction = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun UserCard(
    user: AppUser,
    onClick: () -> Unit,
    onAction: (UserStatus) -> Unit
) {
    val badgeColor = statusColor(user.status)
    GlassCard(accentColor = badgeColor, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.fullName.ifBlank { user.email },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = user.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                if (user.businessName.isNotBlank()) {
                    Text(
                        text = user.businessName,
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentCyan
                    )
                }
            }
            StatusPill(text = user.status.name, color = badgeColor)
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (user.status == UserStatus.PENDING || user.status == UserStatus.REJECTED) {
                Button(
                    onClick = { onAction(UserStatus.APPROVED) },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    modifier = Modifier.weight(1f)
                ) { Text("Approve") }
            }
            if (user.status == UserStatus.PENDING) {
                OutlinedButton(
                    onClick = { onAction(UserStatus.REJECTED) },
                    modifier = Modifier.weight(1f)
                ) { Text("Reject", color = AccentRose) }
            }
            if (user.status == UserStatus.APPROVED) {
                OutlinedButton(
                    onClick = { onAction(UserStatus.SUSPENDED) },
                    modifier = Modifier.weight(1f)
                ) { Text("Suspend", color = AccentAmber) }
                OutlinedButton(
                    onClick = { onAction(UserStatus.BLOCKED) },
                    modifier = Modifier.weight(1f)
                ) { Text("Block", color = AccentRose) }
            }
            if (user.status == UserStatus.BLOCKED || user.status == UserStatus.SUSPENDED) {
                Button(
                    onClick = { onAction(UserStatus.APPROVED) },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    modifier = Modifier.weight(1f)
                ) { Text("Unblock / Restore") }
            }
        }
    }
}

private fun statusColor(status: UserStatus): Color = when (status) {
    UserStatus.APPROVED -> AccentGreen
    UserStatus.PENDING -> AccentAmber
    UserStatus.REJECTED -> AccentRose
    UserStatus.BLOCKED -> AccentRose
    UserStatus.SUSPENDED -> AccentPurple
}
