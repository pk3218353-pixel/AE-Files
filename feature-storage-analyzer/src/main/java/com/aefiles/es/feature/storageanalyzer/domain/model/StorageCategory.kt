package com.aefiles.es.feature.storageanalyzer.domain.model

import androidx.compose.ui.graphics.Color

enum class StorageCategory(
    val title: String,
    val colorHex: Long,
    val extensions: Set<String>
) {
    IMAGES(
        title = "Images",
        colorHex = 0xFF00E5FF,
        extensions = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "svg", "raw")
    ),
    VIDEOS(
        title = "Videos",
        colorHex = 0xFFA855F7,
        extensions = setOf("mp4", "mkv", "avi", "mov", "webm", "flv", "3gp", "ts", "m4v")
    ),
    AUDIO(
        title = "Audio",
        colorHex = 0xFF10B981,
        extensions = setOf("mp3", "flac", "wav", "aac", "ogg", "m4a", "wma", "opus", "mid")
    ),
    DOCUMENTS(
        title = "Documents",
        colorHex = 0xFFF59E0B,
        extensions = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "json", "xml", "epub")
    ),
    APKS(
        title = "APKs & Apps",
        colorHex = 0xFF3B82F6,
        extensions = setOf("apk", "xapk", "apks", "aab")
    ),
    ARCHIVES(
        title = "Archives",
        colorHex = 0xFFF43F5E,
        extensions = setOf("zip", "7z", "tar", "gz", "tgz", "bz2", "rar", "xz", "iso")
    ),
    OTHER(
        title = "System & Other",
        colorHex = 0xFF64748B,
        extensions = emptySet()
    );

    val composeColor: Color
        get() = Color(colorHex)

    companion object {
        fun fromExtension(ext: String): StorageCategory {
            val clean = ext.lowercase().trimStart('.')
            for (category in entries) {
                if (category.extensions.contains(clean)) return category
            }
            return OTHER
        }
    }
}

data class CategoryStorageStats(
    val category: StorageCategory,
    val totalBytes: Long,
    val fileCount: Int,
    val percentageOfUsed: Float
) {
    val formattedBytes: String
        get() {
            if (totalBytes <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (Math.log10(totalBytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, 4)
            return String.format("%.1f %s", totalBytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
        }
}

data class StorageAnalysisReport(
    val totalStorageBytes: Long = 0L,
    val usedStorageBytes: Long = 0L,
    val freeStorageBytes: Long = 0L,
    val usedPercentage: Int = 0,
    val categories: List<CategoryStorageStats> = emptyList(),
    val largestFiles: List<AnalyzedFileItem> = emptyList(),
    val emptyFoldersCount: Int = 0,
    val duplicateFilesCount: Int = 0,
    val duplicateGroups: List<DuplicateFileGroup> = emptyList(),
    val isScanning: Boolean = false,
    val scannedFilesCount: Int = 0
) {
    val reclaimableDuplicateBytes: Long
        get() = duplicateGroups.sumOf { it.reclaimableBytes }

    val formattedReclaimableDuplicates: String
        get() = formatSize(reclaimableDuplicateBytes)

    val formattedTotal: String
        get() = formatSize(totalStorageBytes)

    val formattedUsed: String
        get() = formatSize(usedStorageBytes)

    val formattedFree: String
        get() = formatSize(freeStorageBytes)

    private fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, 4)
        return String.format("%.1f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
    }
}

data class DuplicateFileGroup(
    val sha256: String,
    val sizeBytes: Long,
    val files: List<AnalyzedFileItem>
) {
    val reclaimableBytes: Long
        get() = if (files.size > 1) sizeBytes * (files.size - 1) else 0L

    val shortHash: String
        get() = sha256.take(12)

    val formattedReclaimable: String
        get() {
            if (reclaimableBytes <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (Math.log10(reclaimableBytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, 4)
            return String.format(java.util.Locale.US, "%.1f %s", reclaimableBytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
        }
}

data class AnalyzedFileItem(
    val file: java.io.File,
    val name: String,
    val path: String,
    val size: Long,
    val lastModified: Long,
    val category: StorageCategory
) {
    val formattedSize: String
        get() {
            if (size <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, 4)
            return String.format("%.1f %s", size / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
        }
}
