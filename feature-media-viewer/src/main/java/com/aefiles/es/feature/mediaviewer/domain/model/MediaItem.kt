package com.aefiles.es.feature.mediaviewer.domain.model

import android.net.Uri

data class MediaItem(
    val uri: Uri,
    val name: String,
    val path: String? = null,
    val mediaType: MediaType,
    val mimeType: String,
    val size: Long = 0L,
    val lastModified: Long = 0L,
    val durationMs: Long = 0L,
    val artist: String? = null,
    val album: String? = null,
    val resolution: String? = null
) {
    val isMedia: Boolean
        get() = mediaType.isMedia

    val formattedSize: String
        get() {
            if (size <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
            return String.format("%.1f %s", size / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
        }

    val formattedDuration: String
        get() {
            if (durationMs <= 0) return "00:00"
            val totalSeconds = durationMs / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            val hours = minutes / 60
            return if (hours > 0) {
                String.format("%02d:%02d:%02d", hours, minutes % 60, seconds)
            } else {
                String.format("%02d:%02d", minutes, seconds)
            }
        }
}
