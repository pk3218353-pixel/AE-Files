package com.aefiles.es.core.data.security

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

data class AppLockConfig(
    val isEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val hasPin: Boolean = false
)

@Singleton
class AppLockRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<AppLockConfig> = _config.asStateFlow()

    private fun loadConfig(): AppLockConfig {
        val hasPin = !prefs.getString(KEY_SALT, null).isNullOrBlank() &&
            !prefs.getString(KEY_HASH, null).isNullOrBlank()
        val enabled = hasPin && prefs.getBoolean(KEY_ENABLED, false)
        val biometric = enabled && prefs.getBoolean(KEY_BIOMETRIC, false)
        return AppLockConfig(
            isEnabled = enabled,
            biometricEnabled = biometric,
            hasPin = hasPin
        )
    }

    fun setPin(pin: String, enableLock: Boolean = true): Boolean {
        if (!isValidPin(pin)) return false
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val saltB64 = Base64.getEncoder().encodeToString(salt)
        val hashB64 = hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_SALT, saltB64)
            .putString(KEY_HASH, hashB64)
            .putBoolean(KEY_ENABLED, enableLock)
            .apply()
        _config.value = loadConfig()
        return true
    }

    fun verifyPin(pin: String): Boolean {
        val saltB64 = prefs.getString(KEY_SALT, null) ?: return false
        val hashB64 = prefs.getString(KEY_HASH, null) ?: return false
        return verifyPinHash(pin, saltB64, hashB64)
    }

    fun setLockEnabled(enabled: Boolean) {
        if (enabled && !loadConfig().hasPin) return
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        _config.value = loadConfig()
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC, enabled).apply()
        _config.value = loadConfig()
    }

    fun clearLock() {
        prefs.edit().clear().apply()
        _config.value = AppLockConfig()
    }

    companion object {
        const val PREFS_NAME = "aefiles_app_lock"
        private const val KEY_ENABLED = "lock_enabled"
        private const val KEY_BIOMETRIC = "biometric_enabled"
        private const val KEY_SALT = "pin_salt"
        private const val KEY_HASH = "pin_hash"

        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val PBKDF2_ITERATIONS = 120_000
        private const val KEY_LENGTH_BITS = 256
        private const val SALT_BYTES = 16
        const val MIN_PIN_LENGTH = 4
        const val MAX_PIN_LENGTH = 8

        fun isValidPin(pin: String): Boolean =
            pin.length in MIN_PIN_LENGTH..MAX_PIN_LENGTH && pin.all { it in '0'..'9' }

        internal fun hashPin(pin: String, salt: ByteArray): String {
            val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            val derived = factory.generateSecret(spec).encoded
            spec.clearPassword()
            return Base64.getEncoder().encodeToString(derived)
        }

        internal fun verifyPinHash(pin: String, saltB64: String, expectedHashB64: String): Boolean {
            if (pin.isEmpty() || saltB64.isBlank() || expectedHashB64.isBlank()) return false
            return try {
                val salt = Base64.getDecoder().decode(saltB64)
                val expectedBytes = Base64.getDecoder().decode(expectedHashB64)
                val candidateBytes = Base64.getDecoder().decode(hashPin(pin, salt))
                MessageDigest.isEqual(expectedBytes, candidateBytes)
            } catch (e: Exception) {
                false
            }
        }
    }
}
