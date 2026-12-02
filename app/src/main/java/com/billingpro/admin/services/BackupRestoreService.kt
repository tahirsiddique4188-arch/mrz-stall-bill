package com.billingpro.admin.services

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.billingpro.admin.models.BackupPayload
import com.billingpro.admin.utils.DateUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRestoreService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    fun writeBackupFile(payload: BackupPayload): File {
        val rawBody = json.encodeToString(payload.copy(checksumSha256 = ""))
        val signedPayload = payload.copy(checksumSha256 = sha256(rawBody))
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val file = File(dir, "BillingPro_Backup_${DateUtils.formatFileTimestamp(payload.createdAt)}.json")
        file.writeText(json.encodeToString(signedPayload), Charsets.UTF_8)
        return file
    }

    fun parseAndVerifyBackup(uri: Uri): Result<BackupPayload> = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("Unable to read selected backup file.")
        val payload = json.decodeFromString<BackupPayload>(text)
        if (payload.schemaVersion <= 0) error("Unsupported backup schema version.")
        if (payload.checksumSha256.isNotBlank()) {
            val expected = sha256(json.encodeToString(payload.copy(checksumSha256 = "")))
            if (!expected.equals(payload.checksumSha256, ignoreCase = true)) {
                error("Backup SHA-256 checksum mismatch.")
            }
        }
        payload
    }

    fun buildShareBackupIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun sha256(input: String): String =
        MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}
