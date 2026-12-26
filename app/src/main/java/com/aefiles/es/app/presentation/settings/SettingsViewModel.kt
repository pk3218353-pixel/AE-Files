package com.aefiles.es.app.presentation.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aefiles.es.core.data.preferences.AppAccentColor
import com.aefiles.es.core.data.preferences.AppThemeMode
import com.aefiles.es.core.data.preferences.FileSizeStandard
import com.aefiles.es.core.data.preferences.UserPreferencesRepository
import com.aefiles.es.core.data.security.AppLockRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val appLockRepository: AppLockRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
            }
        }
        viewModelScope.launch {
            appLockRepository.config.collect { lockConfig ->
                _uiState.update { it.copy(appLockConfig = lockConfig) }
            }
        }
        calculateCacheSize()
    }

    fun setThemeMode(mode: AppThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }

    fun setAccentColor(color: AppAccentColor) {
        preferencesRepository.setAccentColor(color)
    }

    fun setGlassBlurEnabled(enabled: Boolean) {
        preferencesRepository.setGlassBlurEnabled(enabled)
    }

    fun setShowHiddenFiles(show: Boolean) {
        preferencesRepository.setShowHiddenFiles(show)
    }

    fun setFileSizeStandard(standard: FileSizeStandard) {
        preferencesRepository.setFileSizeStandard(standard)
        _uiState.update { it.copy(showSizeDialog = false) }
    }

    fun setDefaultStartFolder(folder: String) {
        preferencesRepository.setDefaultStartFolder(folder)
        _uiState.update { it.copy(showFolderDialog = false) }
    }

    fun setDefaultViewMode(mode: String) {
        preferencesRepository.setDefaultViewMode(mode)
    }

    fun setDefaultSortOrder(order: String) {
        preferencesRepository.setDefaultSortOrder(order)
    }

    fun setFtpPort(port: Int) {
        if (port in 1024..65535) {
            preferencesRepository.setFtpPort(port)
            _uiState.update { it.copy(showPortDialog = false, userMessage = "FTP Port set to $port") }
        } else {
            _uiState.update { it.copy(userMessage = "Port must be between 1024 and 65535") }
        }
    }

    fun setFtpAnonymousAllowed(allowed: Boolean) {
        preferencesRepository.setFtpAnonymousAllowed(allowed)
    }

    fun openPortDialog() = _uiState.update { it.copy(showPortDialog = true) }
    fun closePortDialog() = _uiState.update { it.copy(showPortDialog = false) }

    fun openFolderDialog() = _uiState.update { it.copy(showFolderDialog = true) }
    fun closeFolderDialog() = _uiState.update { it.copy(showFolderDialog = false) }

    fun openSizeDialog() = _uiState.update { it.copy(showSizeDialog = true) }
    fun closeSizeDialog() = _uiState.update { it.copy(showSizeDialog = false) }

    fun openResetDialog() = _uiState.update { it.copy(showResetDialog = true) }
    fun closeResetDialog() = _uiState.update { it.copy(showResetDialog = false) }

    fun openLicensesSheet() = _uiState.update { it.copy(showLicensesSheet = true) }
    fun closeLicensesSheet() = _uiState.update { it.copy(showLicensesSheet = false) }

    fun onToggleAppLock(enable: Boolean) {
        if (enable) {
            if (_uiState.value.appLockConfig.hasPin) {
                appLockRepository.setLockEnabled(true)
                _uiState.update { it.copy(userMessage = "App Lock enabled") }
            } else {
                _uiState.update { it.copy(showSetPinDialog = true) }
            }
        } else {
            appLockRepository.setLockEnabled(false)
            _uiState.update { it.copy(userMessage = "App Lock disabled") }
        }
    }

    fun openSetPinDialog() = _uiState.update { it.copy(showSetPinDialog = true) }
    fun closeSetPinDialog() = _uiState.update { it.copy(showSetPinDialog = false) }

    fun saveAppLockPin(pin: String) {
        viewModelScope.launch(Dispatchers.Default) {
            val saved = appLockRepository.setPin(pin, enableLock = true)
            _uiState.update {
                it.copy(
                    showSetPinDialog = false,
                    userMessage = if (saved) "App Lock PIN saved" else "Invalid PIN format"
                )
            }
        }
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        appLockRepository.setBiometricEnabled(enabled)
        _uiState.update {
            it.copy(userMessage = if (enabled) "Biometric unlock enabled" else "Biometric unlock disabled")
        }
    }

    fun resetPreferences() {
        preferencesRepository.resetToDefaults()
        _uiState.update {
            it.copy(
                showResetDialog = false,
                userMessage = "All settings reset to defaults"
            )
        }
    }

    fun clearCache() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val cacheDir = context.cacheDir
                val codeCacheDir = context.codeCacheDir
                var deletedBytes = 0L

                cacheDir?.listFiles()?.forEach { file ->
                    deletedBytes += file.length()
                    file.deleteRecursively()
                }
                codeCacheDir?.listFiles()?.forEach { file ->
                    deletedBytes += file.length()
                    file.deleteRecursively()
                }

                val formatted = formatSize(deletedBytes)
                _uiState.update {
                    it.copy(
                        cacheSizeBytes = 0L,
                        formattedCacheSize = "0 B",
                        userMessage = "Cleaned $formatted of temporary cache"
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(userMessage = "Failed to clear cache: ${e.message}") }
            }
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    private fun calculateCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                var totalBytes = 0L
                context.cacheDir?.walkTopDown()?.forEach { file ->
                    if (file.isFile) totalBytes += file.length()
                }
                _uiState.update {
                    it.copy(
                        cacheSizeBytes = totalBytes,
                        formattedCacheSize = formatSize(totalBytes)
                    )
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    private fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(java.util.Locale.US, "%.1f MB", mb)
        } else {
            val kb = bytes.toDouble() / 1024.0
            String.format(java.util.Locale.US, "%.1f KB", kb)
        }
    }
}
