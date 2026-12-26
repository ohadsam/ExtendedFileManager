package com.efm.filemanager.data.security

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

private const val APP_LOCK_MASTER_KEY_ALIAS = "efm_app_lock_master_key"
private const val APP_LOCK_PREFS_NAME = "efm_app_lock"
private const val KEY_PASSWORD_HASH = "password_hash"
private const val KEY_PASSWORD_SALT = "password_salt"
private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"

/**
 * Gates the whole app behind an optional PIN/password, set up from Settings -- a separate
 * secret and [EncryptedSharedPreferences] file from the Vault's own
 * [com.efm.filemanager.data.vault.VaultAuthRepository] on purpose, so clearing one never
 * touches the other, even though both share the same [hashPassword] scheme. [isEnabledFlow]
 * lets the app-lock gate react live to Settings turning the lock on or off, since (unlike
 * Vault's own gate, which is recreated every time its screen is visited) the gate here is
 * created once for the whole process. See docs/PLAN.md.
 */
@Singleton
class AppLockRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        private val prefs by lazy {
            val masterKey = MasterKey.Builder(context, APP_LOCK_MASTER_KEY_ALIAS).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
            EncryptedSharedPreferences.create(
                context,
                APP_LOCK_PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }

        private val isEnabledState by lazy { MutableStateFlow(prefs.contains(KEY_PASSWORD_HASH)) }
        val isEnabledFlow: StateFlow<Boolean> get() = isEnabledState.asStateFlow()

        var biometricEnabled: Boolean
            get() = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
            set(value) = prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, value).apply()

        suspend fun setPassword(password: CharArray) =
            withContext(Dispatchers.IO) {
                val salt = generateSalt()
                val hash = hashPassword(password, salt)
                prefs
                    .edit()
                    .putString(KEY_PASSWORD_HASH, hash.toBase64())
                    .putString(KEY_PASSWORD_SALT, salt.toBase64())
                    .apply()
                isEnabledState.value = true
            }

        suspend fun verifyPassword(password: CharArray): Boolean =
            withContext(Dispatchers.IO) {
                val storedHash = storedBytes(KEY_PASSWORD_HASH)
                val salt = storedBytes(KEY_PASSWORD_SALT)
                storedHash != null && salt != null && constantTimeEquals(hashPassword(password, salt), storedHash)
            }

        /** Turns the lock off entirely -- forgets the password, salt, and biometric preference. */
        suspend fun disable() =
            withContext(Dispatchers.IO) {
                prefs
                    .edit()
                    .remove(KEY_PASSWORD_HASH)
                    .remove(KEY_PASSWORD_SALT)
                    .putBoolean(KEY_BIOMETRIC_ENABLED, false)
                    .apply()
                isEnabledState.value = false
            }

        private fun storedBytes(key: String): ByteArray? = prefs.getString(key, null)?.let(::fromBase64)
    }

private fun ByteArray.toBase64(): String = Base64.encodeToString(this, Base64.NO_WRAP)

private fun fromBase64(value: String): ByteArray = Base64.decode(value, Base64.NO_WRAP)
