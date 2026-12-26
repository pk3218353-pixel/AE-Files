package com.aefiles.es.feature.archive.domain.model

data class ArchiveEntryItem(
    val entryPath: String,
    val name: String,
    val parentPath: String,
    val isDirectory: Boolean,
    val uncompressedSize: Long = 0L,
    val compressedSize: Long = 0L,
    val lastModified: Long = 0L,
    val isEncrypted: Boolean = false,
    val crc: Long = 0L
) {
    val formattedSize: String
        get() {
            if (isDirectory) return "--"
            if (uncompressedSize <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (Math.log10(uncompressedSize.toDouble()) / Math.log10(1024.0)).toInt()
            return String.format("%.1f %s", uncompressedSize / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
        }

    val formattedCompressedSize: String
        get() {
            if (isDirectory) return "--"
            if (compressedSize <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (Math.log10(compressedSize.toDouble()) / Math.log10(1024.0)).toInt()
            return String.format("%.1f %s", compressedSize / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
        }

    val compressionRatio: String
        get() {
            if (isDirectory || uncompressedSize <= 0 || compressedSize <= 0) return "--"
            val ratio = (compressedSize.toDouble() / uncompressedSize.toDouble()) * 100
            return String.format("%.0f%%", ratio)
        }
}
