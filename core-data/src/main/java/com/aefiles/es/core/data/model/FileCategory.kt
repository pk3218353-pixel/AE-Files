package com.aefiles.es.core.data.model

enum class FileCategory {
    DIRECTORY,
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT,
    ARCHIVE,
    APK,
    CODE,
    OTHER;

    companion object {
        fun fromExtension(extension: String): FileCategory {
            return when (extension.lowercase()) {
                "jpg", "jpeg", "png", "gif", "webp", "bmp", "svg", "heic" -> IMAGE
                "mp4", "mkv", "avi", "mov", "flv", "webm", "3gp", "ts" -> VIDEO
                "mp3", "wav", "flac", "aac", "ogg", "m4a", "wma" -> AUDIO
                "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "csv", "epub" -> DOCUMENT
                "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso" -> ARCHIVE
                "apk", "apks", "xapk", "aab" -> APK
                "kt", "java", "json", "xml", "html", "css", "js", "ts", "py", "c", "cpp", "h", "sh" -> CODE
                else -> OTHER
            }
        }
    }
}
