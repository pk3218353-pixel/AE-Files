package com.aefiles.es.core.data.privileged

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.util.concurrent.TimeUnit

data class PrivilegedAccessStatus(
    val isShizukuInstalled: Boolean,
    val isRootAvailable: Boolean
) {
    val summaryLabel: String
        get() = when {
            isShizukuInstalled && isRootAvailable -> "Shizuku installed • Root binary detected"
            isShizukuInstalled -> "Shizuku installed (grant permission in Shizuku app)"
            isRootAvailable -> "Root binary detected (su)"
            else -> "Standard Android access (install Shizuku for Android/data)"
        }
}

/**
 * Lightweight, dependency-free helper for detecting optional Shizuku / Root
 * availability to handle Android 13+ restricted directories (`Android/data`, `Android/obb`).
 */
object PrivilegedAccessHelper {

    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    private val SU_CANDIDATE_PATHS = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/data/local/su",
        "/data/local/bin/su",
        "/data/local/xbin/su"
    )

    fun checkStatus(context: Context): PrivilegedAccessStatus = PrivilegedAccessStatus(
        isShizukuInstalled = isShizukuInstalled(context),
        isRootAvailable = isRootBinaryAvailable()
    )

    fun isShizukuInstalled(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    SHIZUKU_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun isRootBinaryAvailable(): Boolean =
        SU_CANDIDATE_PATHS.any { path ->
            try {
                File(path).exists()
            } catch (_: Exception) {
                false
            }
        }

    fun isRestrictedAndroidPath(path: String): Boolean {
        val normalized = path.replace('\\', '/').trimEnd('/').lowercase()
        return normalized.contains("/android/data") || normalized.contains("/android/obb")
    }

    /**
     * Escapes a path safely for single-quoted POSIX shell invocation.
     */
    fun quoteShellArg(arg: String): String =
        "'" + arg.replace("'", "'\\''") + "'"

    /**
     * Optional read-only listing via `su -c ls -1a` with a strict timeout.
     * Never invoked automatically; intended only for explicit user action on rooted devices.
     */
    fun listDirectoryWithRoot(path: String, timeoutSeconds: Long = 5): Result<List<String>> {
        if (!isRootBinaryAvailable()) {
            return Result.failure(IllegalStateException("Root binary (su) not available"))
        }
        return try {
            val command = "ls -1a ${quoteShellArg(path)}"
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return Result.failure(IllegalStateException("Root listing timed out"))
            }
            val output = process.inputStream.bufferedReader().use { it.readLines() }
            if (process.exitValue() != 0) {
                Result.failure(IllegalStateException(output.joinToString("\n").ifBlank { "Root command failed" }))
            } else {
                Result.success(output.filter { it.isNotBlank() && it != "." && it != ".." })
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
