package com.aefiles.es.feature.appmanager.domain.model

import android.graphics.drawable.Drawable
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppInfoItem(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val apkSizeBytes: Long,
    val installTimeMillis: Long,
    val lastUpdateTimeMillis: Long,
    val isSystemApp: Boolean,
    val targetSdkVersion: Int,
    val minSdkVersion: Int,
    val sourceDir: String,
    val splitSourceDirs: List<String> = emptyList(),
    val icon: Drawable? = null
) {
    val isSplitApp: Boolean
        get() = splitSourceDirs.isNotEmpty()

    val formattedSize: String
        get() {
            if (apkSizeBytes <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (Math.log10(apkSizeBytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, 4)
            return String.format("%.1f %s", apkSizeBytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
        }

    val formattedInstallDate: String
        get() {
            if (installTimeMillis <= 0) return "Unknown"
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            return sdf.format(Date(installTimeMillis))
        }

    val sanitizedExportFileName: String
        get() {
            val safeName = appName.replace("[^a-zA-Z0-9.-]".toRegex(), "_")
            val safeVersion = versionName.replace("[^a-zA-Z0-9.-]".toRegex(), "_")
            val ext = if (isSplitApp) ".apks" else ".apk"
            return safeName + "_v" + safeVersion + ext
        }
}

enum class AppFilter(val label: String) {
    USER_APPS("User Apps"),
    SYSTEM_APPS("System Apps"),
    ALL("All Apps")
}

enum class AppSortOrder(val label: String) {
    NAME_ASC("App Name (A-Z)"),
    SIZE_DESC("APK Size (Largest)"),
    INSTALL_DATE_DESC("Recently Installed"),
    UPDATE_DATE_DESC("Recently Updated")
}

data class ApkExportProgress(
    val currentAppName: String = "",
    val processedCount: Int = 0,
    val totalCount: Int = 0,
    val failedCount: Int = 0,
    val splitBundleCount: Int = 0,
    val isCompleted: Boolean = false,
    val exportedFiles: List<File> = emptyList(),
    val error: String? = null
)
