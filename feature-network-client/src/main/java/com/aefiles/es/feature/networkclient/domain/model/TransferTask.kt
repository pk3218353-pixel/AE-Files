package com.aefiles.es.feature.networkclient.domain.model

import java.util.Locale
import java.util.UUID

enum class TransferStatus { QUEUED, RUNNING, COMPLETED, FAILED, CANCELLED }
enum class TransferDirection { UPLOAD, DOWNLOAD }

data class TransferTask(
    val id: String = UUID.randomUUID().toString(),
    val serverId: String,
    val serverName: String,
    val fileName: String,
    val sourcePath: String,
    val destinationPath: String,
    val totalBytes: Long,
    val bytesTransferred: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val direction: TransferDirection,
    val status: TransferStatus = TransferStatus.QUEUED,
    val errorMessage: String? = null,
    val startedAt: Long = 0L,
    val completedAt: Long = 0L
) {
    val progressPercentage: Float
        get() = if (totalBytes > 0) (bytesTransferred.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f

    val formattedSpeed: String
        get() {
            val mb = speedBytesPerSec.toDouble() / (1024.0 * 1024.0)
            return if (mb >= 0.1) String.format(Locale.US, "%.1f MB/s", mb)
            else String.format(Locale.US, "%.0f KB/s", speedBytesPerSec / 1024.0)
        }

    val formattedTransferred: String
        get() = RemoteFileItem.formatFileSize(bytesTransferred)

    val formattedTotal: String
        get() = RemoteFileItem.formatFileSize(totalBytes)
}
