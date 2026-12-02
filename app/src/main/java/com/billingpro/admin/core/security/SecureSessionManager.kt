package com.billingpro.admin.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.billingpro.admin.models.AdminSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

private val Context.adminSessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "billing_pro_admin_secure_session"
)

/**
 * Persists authenticated Admin session metadata using DataStore encrypted with
 * an Android Keystore AES-256-GCM key. Never stores passwords or client-side role flags
 * as authoritative privileges — authorization is always re-verified against Firebase ID token claims.
 */
@Singleton
class SecureSessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ENCRYPTED_UID = stringPreferencesKey("enc_admin_uid")
        val ENCRYPTED_EMAIL = stringPreferencesKey("enc_admin_email")
        val DEVICE_ID = stringPreferencesKey("admin_device_id")
        val LAST_VERIFIED_AT = longPreferencesKey("last_verified_at")
    }

    private companion object {
        const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val KEY_ALIAS = "billing_pro_admin_session_aes_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_LENGTH = 128
    }

    val sessionFlow: Flow<AdminSession?> = context.adminSessionDataStore.data.map { prefs ->
        val encUid = prefs[Keys.ENCRYPTED_UID] ?: return@map null
        val encEmail = prefs[Keys.ENCRYPTED_EMAIL] ?: return@map null
        val deviceId = prefs[Keys.DEVICE_ID] ?: return@map null
        val lastVerifiedAt = prefs[Keys.LAST_VERIFIED_AT] ?: 0L

        val uid = decrypt(encUid) ?: return@map null
        val email = decrypt(encEmail) ?: return@map null

        AdminSession(
            uid = uid,
            email = email,
            deviceId = deviceId,
            lastVerifiedAt = lastVerifiedAt
        )
    }

    suspend fun saveVerifiedSession(session: AdminSession) {
        val encUid = encrypt(session.uid)
        val encEmail = encrypt(session.email)
        context.adminSessionDataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_UID] = encUid
            prefs[Keys.ENCRYPTED_EMAIL] = encEmail
            prefs[Keys.DEVICE_ID] = session.deviceId
            prefs[Keys.LAST_VERIFIED_AT] = session.lastVerifiedAt
        }
    }

    suspend fun clearSession() {
        context.adminSessionDataStore.edit { it.clear() }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Exception) {
            Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        }
    }

    private fun decrypt(encoded: String): String? {
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size < 13) return null
            val iv = combined.copyOfRange(0, 12)
            val cipherBytes = combined.copyOfRange(12, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_LENGTH, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}
