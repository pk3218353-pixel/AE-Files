package com.aefiles.es.app.presentation.settings

import com.aefiles.es.core.data.preferences.UserPreferences
import com.aefiles.es.core.data.security.AppLockConfig

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val appLockConfig: AppLockConfig = AppLockConfig(),
    val cacheSizeBytes: Long = 0L,
    val formattedCacheSize: String = "0 B",
    val userMessage: String? = null,
    val showResetDialog: Boolean = false,
    val showLicensesSheet: Boolean = false,
    val showPortDialog: Boolean = false,
    val showFolderDialog: Boolean = false,
    val showSizeDialog: Boolean = false,
    val showSetPinDialog: Boolean = false
)
