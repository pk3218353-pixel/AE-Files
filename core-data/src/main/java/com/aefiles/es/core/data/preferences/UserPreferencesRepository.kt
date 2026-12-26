package com.aefiles.es.core.data.preferences

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("aefiles_user_preferences", Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(loadPreferences())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    private fun loadPreferences(): UserPreferences {
        val themeModeName = prefs.getString("theme_mode", AppThemeMode.DARK.name) ?: AppThemeMode.DARK.name
        val accentColorName = prefs.getString("accent_color", AppAccentColor.NEURAL_CYAN.name) ?: AppAccentColor.NEURAL_CYAN.name
        val glassBlur = prefs.getBoolean("glass_blur", true)
        val showHidden = prefs.getBoolean("show_hidden", false)
        val sizeStandardName = prefs.getString("size_standard", FileSizeStandard.BINARY_1024.name) ?: FileSizeStandard.BINARY_1024.name
        val startFolder = prefs.getString("start_folder", "/storage/emulated/0") ?: "/storage/emulated/0"
        val viewMode = prefs.getString("view_mode", "LIST") ?: "LIST"
        val sortOrder = prefs.getString("sort_order", "DATE_DESC") ?: "DATE_DESC"
        val ftpPort = prefs.getInt("ftp_port", 2121)
        val ftpAnon = prefs.getBoolean("ftp_anon", true)
        val ftpAutoStop = prefs.getBoolean("ftp_autostop", true)

        val themeMode = try { AppThemeMode.valueOf(themeModeName) } catch (e: Exception) { AppThemeMode.DARK }
        val accentColor = try { AppAccentColor.valueOf(accentColorName) } catch (e: Exception) { AppAccentColor.NEURAL_CYAN }
        val sizeStandard = try { FileSizeStandard.valueOf(sizeStandardName) } catch (e: Exception) { FileSizeStandard.BINARY_1024 }

        return UserPreferences(
            themeMode = themeMode,
            accentColor = accentColor,
            glassBlurEnabled = glassBlur,
            showHiddenFiles = showHidden,
            fileSizeStandard = sizeStandard,
            defaultStartFolder = startFolder,
            defaultViewMode = viewMode,
            defaultSortOrder = sortOrder,
            ftpPort = ftpPort,
            ftpAnonymousAllowed = ftpAnon,
            autoStopFtpOnLowBattery = ftpAutoStop
        )
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _preferences.value = _preferences.value.copy(themeMode = mode)
    }

    fun setAccentColor(color: AppAccentColor) {
        prefs.edit().putString("accent_color", color.name).apply()
        _preferences.value = _preferences.value.copy(accentColor = color)
    }

    fun setGlassBlurEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("glass_blur", enabled).apply()
        _preferences.value = _preferences.value.copy(glassBlurEnabled = enabled)
    }

    fun setShowHiddenFiles(show: Boolean) {
        prefs.edit().putBoolean("show_hidden", show).apply()
        _preferences.value = _preferences.value.copy(showHiddenFiles = show)
    }

    fun setFileSizeStandard(standard: FileSizeStandard) {
        prefs.edit().putString("size_standard", standard.name).apply()
        _preferences.value = _preferences.value.copy(fileSizeStandard = standard)
    }

    fun setDefaultStartFolder(folder: String) {
        prefs.edit().putString("start_folder", folder).apply()
        _preferences.value = _preferences.value.copy(defaultStartFolder = folder)
    }

    fun setDefaultViewMode(viewMode: String) {
        prefs.edit().putString("view_mode", viewMode).apply()
        _preferences.value = _preferences.value.copy(defaultViewMode = viewMode)
    }

    fun setDefaultSortOrder(sortOrder: String) {
        prefs.edit().putString("sort_order", sortOrder).apply()
        _preferences.value = _preferences.value.copy(defaultSortOrder = sortOrder)
    }

    fun setFtpPort(port: Int) {
        prefs.edit().putInt("ftp_port", port).apply()
        _preferences.value = _preferences.value.copy(ftpPort = port)
    }

    fun setFtpAnonymousAllowed(allowed: Boolean) {
        prefs.edit().putBoolean("ftp_anon", allowed).apply()
        _preferences.value = _preferences.value.copy(ftpAnonymousAllowed = allowed)
    }

    fun resetToDefaults() {
        prefs.edit().clear().apply()
        _preferences.value = UserPreferences()
    }
}
