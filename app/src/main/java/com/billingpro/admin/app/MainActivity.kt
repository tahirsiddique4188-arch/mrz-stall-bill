package com.billingpro.admin.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billingpro.admin.core.ui.components.LoadingStateView
import com.billingpro.admin.core.ui.theme.BillingProAdminTheme
import com.billingpro.admin.models.AdminAuthState
import com.billingpro.admin.navigation.BillingProAdminShell
import com.billingpro.admin.presentation.auth.AccessDeniedScreen
import com.billingpro.admin.presentation.auth.AdminProvisioningScreen
import com.billingpro.admin.presentation.auth.AuthViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BillingProAdminTheme {
                val authViewModel: AuthViewModel = hiltViewModel()
                val authState by authViewModel.authState.collectAsStateWithLifecycle()

                when (val state = authState) {
                    is AdminAuthState.Checking -> {
                        LoadingStateView("Verifying trusted Admin claims...")
                    }
                    is AdminAuthState.ProvisioningRequired -> {
                        AdminProvisioningScreen(
                            deviceId = state.deviceId,
                            deviceName = state.deviceName,
                            onProvisionWithToken = authViewModel::provisionWithToken,
                            onProvisionWithCredentials = authViewModel::provisionWithCredentials
                        )
                    }
                    is AdminAuthState.AccessDenied -> {
                        AccessDeniedScreen(
                            reason = state.reason,
                            deviceId = state.deviceId,
                            email = state.email,
                            onRetry = authViewModel::verifySession,
                            onSignOut = authViewModel::signOut
                        )
                    }
                    is AdminAuthState.Authorized -> {
                        BillingProAdminShell(
                            session = state.session,
                            onSignOut = authViewModel::signOut
                        )
                    }
                }
            }
        }
    }
}
