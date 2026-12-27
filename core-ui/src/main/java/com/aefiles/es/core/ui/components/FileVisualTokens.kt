package com.aefiles.es.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

data class FileVisualTokens(
    val icon: ImageVector,
    val tint: Color,
    val containerBackground: Color
)

object FileTypeClassifier {
    val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif", "svg")
    val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "flv", "m4v", "ts", "wmv")
    val AUDIO_EXTENSIONS = setOf("mp3", "wav", "flac", "aac", "ogg", "oga", "m4a", "opus", "wma", "mid", "midi")
    val ARCHIVE_EXTENSIONS = setOf("zip", "tar", "gz", "tgz", "tar.gz", "7z", "rar", "bz2", "tbz2", "xz")
    val APK_EXTENSIONS = setOf("apk", "apks", "xapk")
    val PDF_EXTENSIONS = setOf("pdf")
    val DOC_EXTENSIONS = setOf("doc", "docx", "txt", "log", "md", "rtf", "odt")
    val SHEET_EXTENSIONS = setOf("xls", "xlsx", "csv", "ods", "tsv")
    val SLIDE_EXTENSIONS = setOf("ppt", "pptx", "odp")
    val CODE_EXTENSIONS = setOf("kt", "java", "py", "rs", "cpp", "c", "h", "go", "js", "ts", "tsx", "jsx", "html", "css", "json", "xml", "yaml", "yml", "sql", "sh", "gradle")
    val KEY_EXTENSIONS = setOf("kdbx", "key", "pem", "crt", "cer", "jks", "keystore", "pfx", "p12")
    val DB_EXTENSIONS = setOf("sqlite", "sqlite3", "db", "realm")

    fun normalizedExtension(extension: String, name: String = ""): String {
        val raw = extension.ifBlank {
            if (name.contains('.')) name.substringAfterLast('.') else ""
        }
        return raw.lowercase(Locale.ROOT)
    }

    fun isImage(extension: String, name: String = ""): Boolean =
        normalizedExtension(extension, name) in IMAGE_EXTENSIONS

    fun isVideo(extension: String, name: String = ""): Boolean =
        normalizedExtension(extension, name) in VIDEO_EXTENSIONS

    fun isAudio(extension: String, name: String = ""): Boolean =
        normalizedExtension(extension, name) in AUDIO_EXTENSIONS

    fun isArchive(extension: String, name: String = ""): Boolean =
        normalizedExtension(extension, name) in ARCHIVE_EXTENSIONS

    fun isApk(extension: String, name: String = ""): Boolean =
        normalizedExtension(extension, name) in APK_EXTENSIONS

    fun supportsLocalThumbnail(isDirectory: Boolean, extension: String, name: String = ""): Boolean {
        if (isDirectory) return false
        val ext = normalizedExtension(extension, name)
        return ext in IMAGE_EXTENSIONS || ext in VIDEO_EXTENSIONS
    }

    fun supportsRemoteImageThumbnail(isDirectory: Boolean, extension: String, name: String = ""): Boolean {
        if (isDirectory) return false
        val ext = normalizedExtension(extension, name)
        // Exclude svg because Coil requires an extra svg decoder artifact.
        return ext in IMAGE_EXTENSIONS && ext != "svg"
    }

    fun badgeLabel(isDirectory: Boolean, extension: String, name: String = ""): String? {
        if (isDirectory) return null
        val ext = normalizedExtension(extension, name)
        if (ext.isBlank() || ext.length > 6) return null
        return ext.uppercase(Locale.ROOT)
    }
}

fun resolveFileVisualTokens(
    isDirectory: Boolean,
    extension: String,
    isDark: Boolean,
    name: String = ""
): FileVisualTokens {
    if (isDirectory) {
        return FileVisualTokens(
            icon = Icons.Outlined.Folder,
            tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
            containerBackground = if (isDark) Color(0xFF0C4A6E).copy(alpha = 0.55f) else Color(0xFFE0F2FE)
        )
    }

    val ext = FileTypeClassifier.normalizedExtension(extension, name)
    return when (ext) {
        in FileTypeClassifier.IMAGE_EXTENSIONS -> FileVisualTokens(
            icon = Icons.Outlined.Image,
            tint = if (isDark) Color(0xFFF472B6) else Color(0xFFDB2777),
            containerBackground = if (isDark) Color(0xFF500724).copy(alpha = 0.55f) else Color(0xFFFCE7F3)
        )
        in FileTypeClassifier.VIDEO_EXTENSIONS -> FileVisualTokens(
            icon = Icons.Outlined.VideoFile,
            tint = if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48),
            containerBackground = if (isDark) Color(0xFF4C0519).copy(alpha = 0.55f) else Color(0xFFFFE4E6)
        )
        in FileTypeClassifier.AUDIO_EXTENSIONS -> FileVisualTokens(
            icon = Icons.Outlined.AudioFile,
            tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0369A1),
            containerBackground = if (isDark) Color(0xFF082F49).copy(alpha = 0.6f) else Color(0xFFE0F2FE)
        )
        in FileTypeClassifier.APK_EXTENSIONS -> FileVisualTokens(
            icon = Icons.Outlined.Android,
            tint = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A),
            containerBackground = if (isDark) Color(0xFF052E16).copy(alpha = 0.6f) else Color(0xFFDCFCE7)
        )
        in FileTypeClassifier.ARCHIVE_EXTENSIONS -> FileVisualTokens(
            icon = Icons.Outlined.FolderZip,
            tint = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
            containerBackground = if (isDark) Color(0xFF064E3B).copy(alpha = 0.55f) else Color(0xFFD1FAE5)
        )
        in FileTypeClassifier.PDF_EXTENSIONS -> FileVisualTokens(
            icon = Icons.Outlined.PictureAsPdf,
            tint = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626),
            containerBackground = if (isDark) Color(0xFF450A0A).copy(alpha = 0.6f) else Color(0xFFFEE2E2)
        )
        in FileTypeClassifier.SHEET_EXTENSIONS -> FileVisualTokens(
            icon = Icons.Outlined.TableChart,
            tint = if (isDark) Color(0xFF34D399) else Color(0xFF047857),
            containerBackground = if (isDark) Color(0xFF022C22).copy(alpha = 0.6f) else Color(0xFFD1FAE5)
        )
        in FileTypeClassifier.SLIDE_EXTENSIONS -> FileVisualTokens(
            icon = Icons.Outlined.Slideshow,
            tint = if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C),
            containerBackground = if (isDark) Color(0xFF431407).copy(alpha = 0.6f) else Color(0xFFFFEDD5)
        )
        in FileTypeClassifier.DOC_EXTENSIONS -> FileVisualTokens(
            icon = Icons.Outlined.Description,
            tint = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB),
            containerBackground = if (isDark) Color(0xFF172554).copy(alpha = 0.6f) else Color(0xFFDBEAFE)
        )
        in FileTypeClassifier.CODE_EXTENSIONS -> FileVisualTokens(
            icon = Icons.Outlined.Code,
            tint = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED),
            containerBackground = if (isDark) Color(0xFF3B1D66).copy(alpha = 0.55f) else Color(0xFFEDE9FE)
        )
        in FileTypeClassifier.KEY_EXTENSIONS -> FileVisualTokens(
            icon = Icons.Outlined.Key,
            tint = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
            containerBackground = if (isDark) Color(0xFF533104).copy(alpha = 0.55f) else Color(0xFFFEF3C7)
        )
        in FileTypeClassifier.DB_EXTENSIONS -> FileVisualTokens(
            icon = Icons.Outlined.Storage,
            tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488),
            containerBackground = if (isDark) Color(0xFF042F2E).copy(alpha = 0.6f) else Color(0xFFCCFBF1)
        )
        else -> FileVisualTokens(
            icon = Icons.AutoMirrored.Outlined.InsertDriveFile,
            tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
            containerBackground = if (isDark) Color(0xFF1E293B).copy(alpha = 0.6f) else Color(0xFFF1F5F9)
        )
    }
}

@Composable
fun FileExtensionPill(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accentColor.copy(alpha = 0.14f))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            ),
            color = accentColor,
            maxLines = 1
        )
    }
}

@Composable
fun VideoPlayOverlay(
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.58f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.PlayArrow,
            contentDescription = "Video",
            tint = Color.White,
            modifier = Modifier.size(size * 0.68f)
        )
    }
}
