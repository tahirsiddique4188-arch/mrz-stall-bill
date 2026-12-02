package com.billingpro.admin.presentation.backup

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billingpro.admin.core.ui.components.GlassCard
import com.billingpro.admin.core.ui.theme.AccentBlue
import com.billingpro.admin.core.ui.theme.AccentCyan
import com.billingpro.admin.core.ui.theme.AccentGreen
import com.billingpro.admin.core.ui.theme.AccentRose
import com.billingpro.admin.core.ui.theme.TextPrimary
import com.billingpro.admin.core.ui.theme.TextSecondary
import com.billingpro.admin.utils.DateUtils

@Composable
fun BackupScreen(
    viewModel: BackupViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmPhrase by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            confirmPhrase = ""
            viewModel.loadBackupForPreview(uri)
        }
    }

    LaunchedEffect(state.shareBackupIntent) {
        state.shareBackupIntent?.let { intent ->
            context.startActivity(Intent.createChooser(intent, "Export Backup JSON"))
            viewModel.consumeShareIntent()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Backup & Restore", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        Text(
            text = "Create integrity-checked JSON snapshots of your Firebase Realtime Database or restore from a verified archive.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        GlassCard(accentColor = AccentCyan) {
            Text("Export Full Backup", style = MaterialTheme.typography.titleMedium, color = AccentCyan)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Packages users, customers, products, stock adjustments, invoices, and global settings with a SHA-256 checksum.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = viewModel::createBackup,
                enabled = !state.isWorking,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null)
                Text("  Generate & Export Backup")
            }
        }

        GlassCard(accentColor = AccentRose) {
            Text("Destructive Restore", style = MaterialTheme.typography.titleMedium, color = AccentRose)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Restoring a backup overwrites live business nodes in Firebase Realtime Database. Audit logs remain immutable.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { filePicker.launch(arrayOf("application/json", "*/*")) },
                enabled = !state.isWorking,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentRose)
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null)
                Text("  Select Backup File to Restore")
            }
        }

        if (!state.statusMessage.isNullOrBlank()) {
            Text(
                text = state.statusMessage.orEmpty(),
                color = if (state.isError) AccentRose else AccentGreen,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    state.pendingRestorePayload?.let { payload ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRestorePreview,
            title = { Text("Confirm Destructive Restore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Backup Created: ${DateUtils.formatDateTime(payload.createdAt)}")
                    Text("Users: ${payload.users.size} • Customers: ${payload.customers.size}")
                    Text("Products: ${payload.products.size} • Invoices: ${payload.invoices.size}")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Type RESTORE below to overwrite live Firebase records:", color = AccentRose)
                    OutlinedTextField(
                        value = confirmPhrase,
                        onValueChange = { confirmPhrase = it },
                        singleLine = true,
                        label = { Text("Type RESTORE") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::executeRestore,
                    enabled = confirmPhrase.trim() == "RESTORE",
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRose)
                ) { Text("Overwrite & Restore") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissRestorePreview) { Text("Cancel") }
            }
        )
    }
}
