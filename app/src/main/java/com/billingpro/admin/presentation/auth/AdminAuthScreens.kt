package com.billingpro.admin.presentation.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.billingpro.admin.core.ui.components.GlassCard
import com.billingpro.admin.core.ui.components.StatusPill
import com.billingpro.admin.core.ui.theme.AccentBlue
import com.billingpro.admin.core.ui.theme.AccentCyan
import com.billingpro.admin.core.ui.theme.AccentGreen
import com.billingpro.admin.core.ui.theme.AccentPurple
import com.billingpro.admin.core.ui.theme.AccentRose
import com.billingpro.admin.core.ui.theme.NavyBorder
import com.billingpro.admin.core.ui.theme.NavyDeep
import com.billingpro.admin.core.ui.theme.NavySurface
import com.billingpro.admin.core.ui.theme.TextMuted
import com.billingpro.admin.core.ui.theme.TextPrimary
import com.billingpro.admin.core.ui.theme.TextSecondary

/**
 * Secure Admin Device Provisioning Screen.
 * Does NOT expose normal user registration or consumer login.
 * Requires either a server-issued Firebase Custom Token or a pre-provisioned Admin account
 * with verified server-side custom claims (admin=true, role=admin).
 */
@Composable
fun AdminProvisioningScreen(
    deviceId: String,
    deviceName: String,
    onProvisionWithToken: (String) -> Unit,
    onProvisionWithCredentials: (String, String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var mode by remember { mutableIntStateOf(0) } // 0 = Custom Provisioning Token, 1 = Provisioned Admin Credential
    var customToken by remember { mutableStateOf("") }
    var adminEmail by remember { mutableStateOf("") }
    var adminPassword by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(AccentCyan.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AdminPanelSettings,
                contentDescription = "Admin Provisioning",
                tint = AccentCyan,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Billing Pro Admin",
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        StatusPill(text = "SECURE DEVICE PROVISIONING", color = AccentCyan)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Administrator authorization is verified exclusively via trusted Firebase custom claims and the server-managed /admins registry.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(20.dp))

        GlassCard(accentColor = AccentPurple, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Device Hardware Fingerprint",
                style = MaterialTheme.typography.labelMedium,
                color = AccentPurple
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = deviceId,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = deviceName,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                IconButton(onClick = { clipboard.setText(AnnotatedString(deviceId)) }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Device ID", tint = AccentCyan)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        GlassCard(accentColor = AccentBlue, modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = mode == 0,
                    onClick = { mode = 0; validationError = null },
                    label = { Text("Provisioning Token") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentBlue.copy(alpha = 0.25f),
                        selectedLabelColor = TextPrimary
                    )
                )
                FilterChip(
                    selected = mode == 1,
                    onClick = { mode = 1; validationError = null },
                    label = { Text("Provisioned Admin") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentBlue.copy(alpha = 0.25f),
                        selectedLabelColor = TextPrimary
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (mode == 0) {
                Text(
                    text = "Paste the single-use Firebase Admin Custom Token generated by the server provisioning tool.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = customToken,
                    onValueChange = { customToken = it; validationError = null },
                    label = { Text("Firebase Custom Token") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentCyan,
                        unfocusedBorderColor = NavyBorder,
                        focusedContainerColor = NavySurface,
                        unfocusedContainerColor = NavySurface
                    )
                )
            } else {
                Text(
                    text = "Authenticate with a Firebase account that already holds verified server-side Admin custom claims.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = adminEmail,
                    onValueChange = { adminEmail = it; validationError = null },
                    label = { Text("Provisioned Admin Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentCyan,
                        unfocusedBorderColor = NavyBorder,
                        focusedContainerColor = NavySurface,
                        unfocusedContainerColor = NavySurface
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = adminPassword,
                    onValueChange = { adminPassword = it; validationError = null },
                    label = { Text("Admin Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentCyan,
                        unfocusedBorderColor = NavyBorder,
                        focusedContainerColor = NavySurface,
                        unfocusedContainerColor = NavySurface
                    )
                )
            }

            if (!validationError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AccentRose
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    if (mode == 0) {
                        if (customToken.isBlank()) {
                            validationError = "Enter a server-generated Firebase Custom Token."
                        } else {
                            onProvisionWithToken(customToken)
                        }
                    } else {
                        if (adminEmail.isBlank() || !adminEmail.contains("@") || adminPassword.length < 6) {
                            validationError = "Enter a valid provisioned Admin email and password."
                        } else {
                            onProvisionWithCredentials(adminEmail, adminPassword)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Verify & Provision Admin Device")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Zero hardcoded credentials • Server-verified claims only",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

@Composable
fun AccessDeniedScreen(
    reason: String,
    deviceId: String,
    email: String?,
    onRetry: () -> Unit,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(AccentRose.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.GppBad,
                contentDescription = "Access Denied",
                tint = AccentRose,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Access Denied",
            style = MaterialTheme.typography.headlineLarge,
            color = AccentRose
        )
        Spacer(modifier = Modifier.height(8.dp))
        StatusPill(text = "UNAUTHORIZED ADMIN ACCESS BLOCKED", color = AccentRose)
        Spacer(modifier = Modifier.height(20.dp))

        GlassCard(accentColor = AccentRose, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Security Verification Failed",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = reason,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            if (!email.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Account: $email",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Device ID: $deviceId",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Re-Verify Admin Claims")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign Out & Return to Provisioning")
        }
    }
}
