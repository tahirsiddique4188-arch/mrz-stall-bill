package com.billingpro.admin.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billingpro.admin.core.ui.components.GlassCard
import com.billingpro.admin.core.ui.theme.AccentBlue
import com.billingpro.admin.core.ui.theme.AccentCyan
import com.billingpro.admin.core.ui.theme.AccentGreen
import com.billingpro.admin.core.ui.theme.AccentPurple
import com.billingpro.admin.core.ui.theme.AccentRose
import com.billingpro.admin.core.ui.theme.TextPrimary
import com.billingpro.admin.core.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.settings

    var businessName by remember { mutableStateOf(s.businessName) }
    var businessAddress by remember { mutableStateOf(s.businessAddress) }
    var businessLogoUrl by remember { mutableStateOf(s.businessLogoUrl) }
    var whatsappNumber by remember { mutableStateOf(s.whatsappNumber) }
    var callNumber by remember { mutableStateOf(s.callNumber) }
    var currencyCode by remember { mutableStateOf(s.currencyCode.ifBlank { "INR" }) }
    var currencySymbol by remember { mutableStateOf(s.currencySymbol.ifBlank { "₹" }) }
    var taxPercent by remember { mutableStateOf(s.defaultTaxPercent.toString()) }
    var invoicePrefix by remember { mutableStateOf(s.invoicePrefix.ifBlank { "INV" }) }

    LaunchedEffect(s.updatedAt) {
        businessName = s.businessName
        businessAddress = s.businessAddress
        businessLogoUrl = s.businessLogoUrl
        whatsappNumber = s.whatsappNumber
        callNumber = s.callNumber
        currencyCode = s.currencyCode.ifBlank { "INR" }
        currencySymbol = s.currencySymbol.ifBlank { "₹" }
        taxPercent = s.defaultTaxPercent.toString()
        invoicePrefix = s.invoicePrefix.ifBlank { "INV" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Global Business & Contact Settings", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        Text(
            text = "Stored at /global_settings and automatically synchronized with Billing Pro User apps (Android & Windows).",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        GlassCard(accentColor = AccentCyan) {
            Text("Business Identity", style = MaterialTheme.typography.titleMedium, color = AccentCyan)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("Global Business Name *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = businessAddress, onValueChange = { businessAddress = it }, label = { Text("Business Address") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = businessLogoUrl, onValueChange = { businessLogoUrl = it }, label = { Text("Business Logo URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }

        GlassCard(accentColor = AccentGreen) {
            Text("WhatsApp & Call Support", style = MaterialTheme.typography.titleMedium, color = AccentGreen)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = whatsappNumber, onValueChange = { whatsappNumber = it }, label = { Text("WhatsApp Contact Number (with country code)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = callNumber, onValueChange = { callNumber = it }, label = { Text("Call Contact Number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }

        GlassCard(accentColor = AccentPurple) {
            Text("Currency & Billing Defaults", style = MaterialTheme.typography.titleMedium, color = AccentPurple)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = currencyCode, onValueChange = { currencyCode = it }, label = { Text("Currency Code") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = currencySymbol, onValueChange = { currencySymbol = it }, label = { Text("Symbol") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = taxPercent, onValueChange = { taxPercent = it }, label = { Text("Default Tax %") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = invoicePrefix, onValueChange = { invoicePrefix = it }, label = { Text("Invoice Prefix") }, modifier = Modifier.weight(1f), singleLine = true)
            }
        }

        if (!state.statusMessage.isNullOrBlank()) {
            Text(
                text = state.statusMessage.orEmpty(),
                color = if (state.isError) AccentRose else AccentGreen,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Button(
            onClick = {
                viewModel.saveSettings(
                    businessName, businessAddress, businessLogoUrl,
                    whatsappNumber, callNumber, currencyCode, currencySymbol, taxPercent, invoicePrefix
                )
            },
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
        ) {
            Icon(Icons.Rounded.Save, contentDescription = null)
            Text("  Save & Sync Global Settings")
        }
    }
}
