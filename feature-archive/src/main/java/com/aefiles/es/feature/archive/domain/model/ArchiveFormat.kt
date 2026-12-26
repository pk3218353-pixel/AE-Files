package com.aefiles.es.feature.archive.domain.model

import java.io.File
import java.util.Locale

enum class ArchiveFormat(val extension: String, val displayName: String, val supportsPassword: Boolean) {
    ZIP("zip", "ZIP Archive", true),
    SEVEN_Z("7z", "7-Zip Archive", true),
    TAR("tar", "TAR Tape Archive", false),
    TAR_GZ("tar.gz", "GZipped TAR (.tar.gz)", false),
    TAR_BZ2("tar.bz2", "BZip2 TAR (.tar.bz2)", false),
    RAR("rar", "RAR Archive", false),
    UNKNOWN("", "Generic Archive", false);

    companion object {
        fun fromFileName(fileName: String): ArchiveFormat {
            val name = fileName.lowercase(Locale.getDefault())
            return when {
                name.endsWith(".tar.gz") || name.endsWith(".tgz") -> TAR_GZ
                name.endsWith(".tar.bz2") || name.endsWith(".tbz2") -> TAR_BZ2
                name.endsWith(".zip") || name.endsWith(".jar") || name.endsWith(".apk") -> ZIP
                name.endsWith(".7z") -> SEVEN_Z
                name.endsWith(".tar") -> TAR
                name.endsWith(".rar") -> RAR
                else -> UNKNOWN
            }
        }

        fun fromFile(file: File): ArchiveFormat = fromFileName(file.name)

        fun isArchive(file: File): Boolean {
            if (file.isDirectory) return false
            return fromFile(file) != UNKNOWN
        }

        fun isArchive(fileName: String): Boolean {
            return fromFileName(fileName) != UNKNOWN
        }
    }
}

enum class ArchiveEncryptionMethod {
    AES_256,
    STANDARD_ZIP
}

enum class ArchiveCompressionLevel {
    STORE,
    FAST,
    NORMAL,
    MAXIMUM
}

data class ArchiveCompressionOptions(
    val format: ArchiveFormat = ArchiveFormat.ZIP,
    val password: String? = null,
    val encryptionMethod: ArchiveEncryptionMethod = ArchiveEncryptionMethod.AES_256,
    val compressionLevel: ArchiveCompressionLevel = ArchiveCompressionLevel.NORMAL
)
