package com.billingpro.admin.presentation.backup

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billingpro.admin.core.result.AppResult
import com.billingpro.admin.models.BackupPayload
import com.billingpro.admin.repositories.BackupRepository
import com.billingpro.admin.services.BackupRestoreService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BackupUiState(
    val isWorking: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val pendingRestorePayload: BackupPayload? = null,
    val shareBackupIntent: Intent? = null
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupRepository: BackupRepository,
    private val backupService: BackupRestoreService
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun createBackup() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isWorking = true, statusMessage = null, shareBackupIntent = null)
            when (val res = backupRepository.buildBackupPayload()) {
                is AppResult.Success -> {
                    try {
                        val file = backupService.writeBackupFile(res.data)
                        val intent = backupService.buildShareBackupIntent(file)
                        _uiState.value = _uiState.value.copy(
                            isWorking = false,
                            isError = false,
                            statusMessage = "SHA-256 verified backup created: ${file.name}",
                            shareBackupIntent = intent
                        )
                    } catch (e: Exception) {
                        _uiState.value = _uiState.value.copy(
                            isWorking = false,
                            isError = true,
                            statusMessage = e.localizedMessage ?: "Failed to write backup file."
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.value = _uiState.value.copy(isWorking = false, isError = true, statusMessage = res.message)
                }
            }
        }
    }

    fun consumeShareIntent() {
        _uiState.value = _uiState.value.copy(shareBackupIntent = null)
    }

    fun loadBackupForPreview(uri: Uri) {
        val parsed = backupService.parseAndVerifyBackup(uri)
        parsed.fold(
            onSuccess = { payload ->
                _uiState.value = _uiState.value.copy(
                    isError = false,
                    pendingRestorePayload = payload,
                    statusMessage = "Backup verified. Review summary before confirming destructive restore."
                )
            },
            onFailure = { e ->
                _uiState.value = _uiState.value.copy(
                    isError = true,
                    pendingRestorePayload = null,
                    statusMessage = e.localizedMessage ?: "Invalid backup file."
                )
            }
        )
    }

    fun dismissRestorePreview() {
        _uiState.value = _uiState.value.copy(pendingRestorePayload = null)
    }

    fun executeRestore() {
        val payload = _uiState.value.pendingRestorePayload ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isWorking = true, pendingRestorePayload = null)
            when (val res = backupRepository.restoreBackupPayload(payload)) {
                is AppResult.Success -> _uiState.value = _uiState.value.copy(
                    isWorking = false, isError = false,
                    statusMessage = "Firebase database restored successfully and audit log recorded."
                )
                is AppResult.Error -> _uiState.value = _uiState.value.copy(
                    isWorking = false, isError = true, statusMessage = res.message
                )
            }
        }
    }
}
