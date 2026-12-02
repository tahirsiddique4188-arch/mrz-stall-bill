package com.billingpro.admin.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billingpro.admin.models.AdminAuthState
import com.billingpro.admin.repositories.AuthRepository
import com.billingpro.admin.services.FirebaseSyncService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val syncService: FirebaseSyncService
) : ViewModel() {

    val authState: StateFlow<AdminAuthState> = authRepository.observeAuthState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminAuthState.Checking)

    init {
        verifySession()
    }

    fun verifySession() {
        viewModelScope.launch {
            val result = authRepository.verifyCurrentAdminSession()
            if (result is AdminAuthState.Authorized) {
                syncService.startSync()
            } else {
                syncService.stopSync()
            }
        }
    }

    fun provisionWithToken(token: String) {
        if (token.isBlank()) return
        viewModelScope.launch {
            val result = authRepository.provisionWithCustomToken(token)
            if (result is AdminAuthState.Authorized) {
                syncService.startSync()
            }
        }
    }

    fun provisionWithCredentials(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) return
        viewModelScope.launch {
            val result = authRepository.provisionWithAdminCredentials(email, password)
            if (result is AdminAuthState.Authorized) {
                syncService.startSync()
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            syncService.stopSync()
            authRepository.signOut()
        }
    }
}
