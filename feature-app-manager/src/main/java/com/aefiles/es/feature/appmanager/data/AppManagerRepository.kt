package com.aefiles.es.feature.appmanager.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import com.aefiles.es.feature.appmanager.domain.model.ApkExportProgress
import com.aefiles.es.feature.appmanager.domain.model.AppInfoItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppManagerRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    suspend fun getInstalledApps(): List<AppInfoItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(PackageManager.GET_META_DATA)
        }

        val results = mutableListOf<AppInfoItem>()
        for (pkg in packages) {
            val appInfo = pkg.applicationInfo ?: continue
            val appName = pm.getApplicationLabel(appInfo).toString()
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val sourceDir = appInfo.sourceDir ?: ""
            val apkFile = File(sourceDir)
            val apkSize = if (apkFile.exists()) apkFile.length() else 0L

            val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkg.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkg.versionCode.toLong()
            }

            val icon = try {
                pm.getApplicationIcon(appInfo)
            } catch (e: Exception) {
                null
            }

            val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                appInfo.minSdkVersion
            } else {
                21
            }

            results.add(
                AppInfoItem(
                    packageName = pkg.packageName,
                    appName = if (appName.isBlank()) pkg.packageName else appName,
                    versionName = pkg.versionName ?: "1.0",
                    versionCode = vCode,
                    apkSizeBytes = apkSize,
                    installTimeMillis = pkg.firstInstallTime,
                    lastUpdateTimeMillis = pkg.lastUpdateTime,
                    isSystemApp = isSystem,
                    targetSdkVersion = appInfo.targetSdkVersion,
                    minSdkVersion = minSdk,
                    sourceDir = sourceDir,
                    icon = icon
                )
            )
        }

        results.sortedBy { it.appName.lowercase() }
    }

    suspend fun exportApk(app: AppInfoItem, destinationDir: File): File = withContext(Dispatchers.IO) {
        if (!destinationDir.exists() && !destinationDir.mkdirs()) {
            throw IOException("Cannot create backup folder: ${destinationDir.absolutePath}")
        }
        if (app.sourceDir.isBlank()) {
            throw IOException("APK path unavailable for ${app.appName}")
        }

        val sourceApk = File(app.sourceDir)
        if (!sourceApk.exists() || !sourceApk.canRead()) {
            throw IOException("Cannot read APK file for ${app.appName}")
        }
        val targetApk = File(destinationDir, app.sanitizedExportFileName)

        try {
            FileInputStream(sourceApk).use { input ->
                FileOutputStream(targetApk).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                    output.flush()
                }
            }
        } catch (e: Exception) {
            targetApk.delete()
            throw e
        }

        MediaScannerConnection.scanFile(
            context,
            arrayOf(targetApk.absolutePath),
            arrayOf("application/vnd.android.package-archive"),
            null
        )

        targetApk
    }

    fun batchExportApks(apps: List<AppInfoItem>, destinationDir: File): Flow<ApkExportProgress> = flow {
        if (!destinationDir.exists() && !destinationDir.mkdirs()) {
            emit(
                ApkExportProgress(
                    isCompleted = true,
                    totalCount = apps.size,
                    failedCount = apps.size,
                    error = "Cannot create backup folder: ${destinationDir.absolutePath}"
                )
            )
            return@flow
        }

        val total = apps.size
        val exported = mutableListOf<File>()
        var failedCount = 0
        var lastError: String? = null

        emit(ApkExportProgress(currentAppName = "Starting APK backup...", processedCount = 0, totalCount = total))

        var count = 0
        for (app in apps) {
            emit(
                ApkExportProgress(
                    currentAppName = app.appName,
                    processedCount = count,
                    totalCount = total,
                    failedCount = failedCount
                )
            )
            try {
                if (app.sourceDir.isBlank()) {
                    throw IOException("APK path unavailable")
                }
                val source = File(app.sourceDir)
                if (!source.exists() || !source.canRead()) {
                    throw IOException("Cannot read APK file")
                }
                val target = File(destinationDir, app.sanitizedExportFileName)
                try {
                    FileInputStream(source).use { input ->
                        FileOutputStream(target).use { output ->
                            input.copyTo(output, bufferSize = 64 * 1024)
                            output.flush()
                        }
                    }
                    exported.add(target)
                } catch (e: Exception) {
                    target.delete()
                    throw e
                }
            } catch (e: Exception) {
                failedCount++
                lastError = "${app.appName}: ${e.localizedMessage ?: "Export failed"}"
            }
            count++
        }

        if (exported.isNotEmpty()) {
            MediaScannerConnection.scanFile(
                context,
                exported.map { it.absolutePath }.toTypedArray(),
                Array(exported.size) { "application/vnd.android.package-archive" },
                null
            )
        }

        emit(
            ApkExportProgress(
                isCompleted = true,
                processedCount = total,
                totalCount = total,
                failedCount = failedCount,
                exportedFiles = exported,
                error = lastError
            )
        )
    }.flowOn(Dispatchers.IO)

    fun launchApp(packageName: String): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    fun openAppDetails(packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getDefaultBackupDirectory(): File {
        val documents = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val backupDir = File(documents, "Ae File Explorer/APKs")
        if (!backupDir.exists()) {
            backupDir.mkdirs()
        }
        return backupDir
    }
}
