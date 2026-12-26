package com.aefiles.es.feature.networkclient.domain.model

import java.util.Locale

data class RemoteFileItem(
    val id: String,
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long = 0L,
    val lastModified: Long = 0L,
    val formattedSize: String = "",
    val permissions: String = "",
    val protocol: NetworkProtocol,
    val serverId: String
) {
    val extension: String
        get() = if (isDirectory) "" else name.substringAfterLast('.', "")

    companion object {
        fun formatFileSize(bytes: Long): String {
            if (bytes <= 0) return "0 B"
            val kb = bytes / 1024.0
            val mb = kb / 1024.0
            val gb = mb / 1024.0
            return when {
                gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
                mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
                kb >= 1.0 -> String.format(Locale.US, "%.1f KB", kb)
                else -> "$bytes B"
            }
        }
    }
}
