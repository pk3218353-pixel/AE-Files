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
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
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
            val splitDirs = appInfo.splitSourceDirs?.filter { it.isNotBlank() } ?: emptyList()
            val apkFile = File(sourceDir)
            val baseSize = if (apkFile.exists()) apkFile.length() else 0L
            val splitSize = splitDirs.sumOf { path ->
                val splitFile = File(path)
                if (splitFile.exists()) splitFile.length() else 0L
            }
            val apkSize = baseSize + splitSize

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
                    splitSourceDirs = splitDirs,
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
        val targetFile = writeApkOrBundle(app, destinationDir)
        val mime = if (app.isSplitApp) "application/zip" else "application/vnd.android.package-archive"
        MediaScannerConnection.scanFile(
            context,
            arrayOf(targetFile.absolutePath),
            arrayOf(mime),
            null
        )
        targetFile
    }

    suspend fun prepareShareFile(app: AppInfoItem): File = withContext(Dispatchers.IO) {
        if (!app.isSplitApp) {
            if (app.sourceDir.isBlank()) {
                throw IOException("APK path unavailable for ${app.appName}")
            }
            val source = File(app.sourceDir)
            if (!source.exists() || !source.canRead()) {
                throw IOException("Cannot read APK file for ${app.appName}")
            }
            return@withContext source
        }
        val shareDir = File(context.cacheDir, "shared_apks")
        if (shareDir.exists()) {
            shareDir.listFiles()?.forEach { it.delete() }
        } else if (!shareDir.mkdirs()) {
            throw IOException("Cannot create temporary share folder")
        }
        writeApkOrBundle(app, shareDir)
    }

    private fun writeApkOrBundle(app: AppInfoItem, destinationDir: File): File {
        if (app.sourceDir.isBlank()) {
            throw IOException("APK path unavailable for ${app.appName}")
        }
        val sourceApk = File(app.sourceDir)
        if (!sourceApk.exists() || !sourceApk.canRead()) {
            throw IOException("Cannot read APK file for ${app.appName}")
        }
        val targetFile = File(destinationDir, app.sanitizedExportFileName)
        if (app.isSplitApp) {
            val splitFiles = app.splitSourceDirs.map { path ->
                val split = File(path)
                if (!split.exists() || !split.canRead()) {
                    throw IOException("Cannot read split APK ${split.name} for ${app.appName}")
                }
                split
            }
            writeSplitBundle(sourceApk, splitFiles, targetFile)
        } else {
            try {
                FileInputStream(sourceApk).use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                        output.flush()
                    }
                }
            } catch (e: Exception) {
                targetFile.delete()
                throw e
            }
        }
        return targetFile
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
        var splitBundleCount = 0
        var lastError: String? = null

        emit(ApkExportProgress(currentAppName = "Starting APK backup...", processedCount = 0, totalCount = total))

        var count = 0
        for (app in apps) {
            emit(
                ApkExportProgress(
                    currentAppName = app.appName,
                    processedCount = count,
                    totalCount = total,
                    failedCount = failedCount,
                    splitBundleCount = splitBundleCount
                )
            )
            try {
                val target = writeApkOrBundle(app, destinationDir)
                exported.add(target)
                if (app.isSplitApp) splitBundleCount++
            } catch (e: Exception) {
                failedCount++
                lastError = "${app.appName}: ${e.localizedMessage ?: "Export failed"}"
            }
            count++
        }

        if (exported.isNotEmpty()) {
            val mimes = exported.map { file ->
                if (file.name.endsWith(".apks", ignoreCase = true)) {
                    "application/zip"
                } else {
                    "application/vnd.android.package-archive"
                }
            }.toTypedArray()
            MediaScannerConnection.scanFile(
                context,
                exported.map { it.absolutePath }.toTypedArray(),
                mimes,
                null
            )
        }

        emit(
            ApkExportProgress(
                isCompleted = true,
                processedCount = total,
                totalCount = total,
                failedCount = failedCount,
                splitBundleCount = splitBundleCount,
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

    companion object {
        internal fun writeSplitBundle(baseApk: File, splitApks: List<File>, targetBundle: File) {
            val usedNames = mutableSetOf<String>()
            try {
                ZipOutputStream(BufferedOutputStream(FileOutputStream(targetBundle), 64 * 1024)).use { zos ->
                    // APKs are already ZIP archives, so store without re-compressing for speed.
                    zos.setLevel(Deflater.NO_COMPRESSION)

                    usedNames.add("base.apk")
                    val entries = buildList {
                        add("base.apk" to baseApk)
                        for (split in splitApks) {
                            val rawName = split.name.ifBlank { "split.apk" }
                            var entryName = rawName
                            var suffix = 1
                            while (!usedNames.add(entryName)) {
                                val dot = rawName.lastIndexOf('.')
                                entryName = if (dot > 0) {
                                    "${rawName.substring(0, dot)}_$suffix${rawName.substring(dot)}"
                                } else {
                                    "${rawName}_$suffix"
                                }
                                suffix++
                            }
                            add(entryName to split)
                        }
                    }

                    for ((entryName, file) in entries) {
                        val zipEntry = ZipEntry(entryName)
                        zos.putNextEntry(zipEntry)
                        FileInputStream(file).use { input ->
                            input.copyTo(zos, bufferSize = 64 * 1024)
                        }
                        zos.closeEntry()
                    }
                    zos.flush()
                }
            } catch (e: Exception) {
                targetBundle.delete()
                throw e
            }
        }
    }
}
