package com.aefiles.es.feature.localfiles.presentation.components

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ApkIconLoader {
    private val cache = LruCache<String, Bitmap>(64)

    fun getCached(path: String): Bitmap? = cache.get(path)

    suspend fun loadIcon(context: Context, apkPath: String): Bitmap? = withContext(Dispatchers.IO) {
        cache.get(apkPath)?.let { return@withContext it }
        try {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apkPath, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkPath, 0)
            } ?: return@withContext null

            val appInfo = pkgInfo.applicationInfo ?: return@withContext null
            appInfo.sourceDir = apkPath
            appInfo.publicSourceDir = apkPath
            val bitmap = appInfo.loadIcon(pm).toBitmap(128, 128)
            cache.put(apkPath, bitmap)
            bitmap
        } catch (_: Exception) {
            null
        }
    }
}
