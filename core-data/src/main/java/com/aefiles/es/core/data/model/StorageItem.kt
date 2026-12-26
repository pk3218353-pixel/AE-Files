package com.aefiles.es.core.data.model

data class StorageItem(
    val id: String,
    val name: String,
    val path: String,
    val uriString: String? = null,
    val size: Long = 0L,
    val lastModified: Long = 0L,
    val isDirectory: Boolean = false,
    val mimeType: String? = null,
    val category: FileCategory = if (isDirectory) FileCategory.DIRECTORY else FileCategory.OTHER,
    val storageType: StorageType = StorageType.LOCAL,
    val childrenCount: Int? = null,
    val isReadable: Boolean = true,
    val isWritable: Boolean = true,
    val extension: String = "",
    val isSaf: Boolean = false,
    val permissions: String = if (isDirectory) "drwxr-xr-x" else "-rw-r--r--",
    val techTag: String? = null,
    val hashBadge: String? = null
) {
    val formattedSize: String
        get() {
            if (isDirectory) {
                val count = childrenCount ?: 0
                return "$count items"
            }
            if (size <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            var digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
            if (digitGroups >= units.size) digitGroups = units.size - 1
            val value = size / Math.pow(1024.0, digitGroups.toDouble())
            return String.format(java.util.Locale.US, "%.1f %s", value, units[digitGroups])
        }

    val badgeLabel: String?
        get() {
            if (techTag != null) return techTag
            if (isDirectory) {
                val count = childrenCount ?: 0
                return if (count > 0) "$count items" else null
            }
            return when (extension.lowercase()) {
                "tar.gz", "tgz", "gz", "tar", "zip", "7z", "rar" -> "ARCHIVE"
                "kdbx", "key", "pem", "keystore" -> "AES-256"
                "patch", "diff" -> "PATCH"
                "svg", "ai" -> "VECTOR"
                "sqlite", "db", "realm" -> "SQLITE"
                "json", "yaml", "yml", "toml", "xml" -> "CONFIG"
                "kt", "java", "py", "rs", "cpp", "c", "go", "js", "ts" -> "CODE"
                "pdf" -> "PDF"
                "apk", "apks" -> "APK"
                else -> if (extension.isNotBlank() && extension.length <= 5) extension.uppercase() else null
            }
        }
}