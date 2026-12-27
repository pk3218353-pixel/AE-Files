package com.aefiles.es.feature.mediaviewer.data.util

import android.content.ContentResolver
import android.net.Uri
import android.webkit.MimeTypeMap
import com.aefiles.es.feature.mediaviewer.domain.model.MediaType
import java.io.File
import java.util.Locale

object MimeUtils {

    fun getMimeType(pathOrName: String): String {
        val ext = getExtension(pathOrName)
        if (ext.isBlank()) return "*/*"

        val mapMime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext.lowercase(Locale.ROOT))
        if (!mapMime.isNullOrBlank()) return mapMime

        return when (ext.lowercase(Locale.ROOT)) {
            // Images
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "svg" -> "image/svg+xml"
            "bmp" -> "image/bmp"
            "heic", "heif" -> "image/heif"
            "avif" -> "image/avif"

            // Videos
            "mp4" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "avi" -> "video/x-msvideo"
            "mov" -> "video/quicktime"
            "3gp" -> "video/3gpp"
            "ts" -> "video/mp2t"
            "flv" -> "video/x-flv"

            // Audios
            "mp3" -> "audio/mpeg"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            "aac" -> "audio/aac"
            "ogg", "oga" -> "audio/ogg"
            "m4a" -> "audio/mp4"
            "opus" -> "audio/opus"
            "mid", "midi" -> "audio/midi"

            // Documents
            "pdf" -> "application/pdf"
            "txt", "log", "md" -> "text/plain"
            "json" -> "application/json"
            "xml" -> "text/xml"
            "html", "htm" -> "text/html"
            "doc", "docx" -> "application/msword"
            "xls", "xlsx" -> "application/vnd.ms-excel"
            "ppt", "pptx" -> "application/vnd.ms-powerpoint"

            // Archives
            "zip" -> "application/zip"
            "tar" -> "application/x-tar"
            "gz" -> "application/gzip"
            "7z" -> "application/x-7z-compressed"
            "rar" -> "application/vnd.rar"
            "apk" -> "application/vnd.android.package-archive"
            "apks" -> "application/zip"

            else -> "*/*"
        }
    }

    fun getMediaType(mimeType: String, filename: String = ""): MediaType {
        if (mimeType.startsWith("image/")) return MediaType.IMAGE
        if (mimeType.startsWith("video/")) return MediaType.VIDEO
        if (mimeType.startsWith("audio/")) return MediaType.AUDIO

        val ext = getExtension(filename).lowercase(Locale.ROOT)
        return when (ext) {
            "jpg", "jpeg", "png", "webp", "gif", "svg", "bmp", "heic", "heif", "avif" -> MediaType.IMAGE
            "mp4", "mkv", "webm", "avi", "mov", "3gp", "ts", "flv" -> MediaType.VIDEO
            "mp3", "flac", "wav", "aac", "ogg", "oga", "m4a", "opus" -> MediaType.AUDIO
            "pdf", "txt", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "json", "xml", "html", "md" -> MediaType.DOCUMENT
            "zip", "tar", "gz", "7z", "rar", "apk" -> MediaType.ARCHIVE
            else -> MediaType.OTHER
        }
    }

    fun getExtension(pathOrName: String): String {
        val lastDot = pathOrName.lastIndexOf('.')
        if (lastDot == -1 || lastDot == pathOrName.length - 1) return ""
        val candidate = pathOrName.substring(lastDot + 1)
        return if (candidate.contains("/") || candidate.contains("\\")) "" else candidate
    }
}
