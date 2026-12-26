package com.aefiles.es.core.data.model

data class StorageStats(
    val totalBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val appsBytes: Long = 0L,
    val mediaBytes: Long = 0L,
    val systemBytes: Long = 0L,
    val storageTypeLabel: String = "Internal Storage",
    val storageTechnology: String = "Local",
    val filesystemType: String = "POSIX",
    val mountMode: String = "RW",
    val nodeName: String = "storage"
) {
    val usedPercentage: Int
        get() = if (totalBytes > 0) ((usedBytes.toDouble() / totalBytes.toDouble()) * 100).toInt() else 0

    val formattedTotal: String
        get() = formatBytes(totalBytes)

    val formattedFree: String
        get() = formatBytes(freeBytes)

    val formattedUsed: String
        get() = formatBytes(usedBytes)

    val formattedApps: String
        get() = formatBytes(appsBytes)

    val formattedMedia: String
        get() = formatBytes(mediaBytes)

    val formattedSystem: String
        get() = formatBytes(systemBytes)

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 GB"
        val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.1f GB", gb)
    }
}