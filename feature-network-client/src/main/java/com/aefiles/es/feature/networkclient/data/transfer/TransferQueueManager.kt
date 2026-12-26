package com.aefiles.es.feature.networkclient.data.transfer

import android.os.Environment
import com.aefiles.es.feature.networkclient.data.protocol.FtpClientManager
import com.aefiles.es.feature.networkclient.data.protocol.SftpClientManager
import com.aefiles.es.feature.networkclient.data.protocol.SmbClientManager
import com.aefiles.es.feature.networkclient.data.protocol.WebDavClientManager
import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import com.aefiles.es.feature.networkclient.domain.model.TransferDirection
import com.aefiles.es.feature.networkclient.domain.model.TransferStatus
import com.aefiles.es.feature.networkclient.domain.model.TransferTask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransferQueueManager @Inject constructor(
    private val smbManager: SmbClientManager,
    private val ftpManager: FtpClientManager,
    private val webDavManager: WebDavClientManager,
    private val sftpManager: SftpClientManager
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val _transfers = MutableStateFlow<List<TransferTask>>(emptyList())
    val transfers: StateFlow<List<TransferTask>> = _transfers.asStateFlow()

    private var isProcessing = false

    fun enqueueDownload(server: ServerConnection, remoteItem: RemoteFileItem, targetLocalFolder: File? = null): String {
        val destFolder = targetLocalFolder ?: File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AeTransfers")
        if (!destFolder.exists()) destFolder.mkdirs()
        val destFile = File(destFolder, remoteItem.name)

        val task = TransferTask(
            serverId = server.id,
            serverName = server.name,
            fileName = remoteItem.name,
            sourcePath = remoteItem.path,
            destinationPath = destFile.absolutePath,
            totalBytes = remoteItem.size,
            direction = TransferDirection.DOWNLOAD,
            status = TransferStatus.QUEUED
        )

        _transfers.update { it + task }
        processQueue(server)
        return task.id
    }

    fun enqueueUpload(server: ServerConnection, localFile: File, remoteDestFolder: String): String {
        val cleanDest = if (remoteDestFolder.isBlank() || remoteDestFolder == "/") "/${localFile.name}" else "$remoteDestFolder/${localFile.name}"

        val task = TransferTask(
            serverId = server.id,
            serverName = server.name,
            fileName = localFile.name,
            sourcePath = localFile.absolutePath,
            destinationPath = cleanDest,
            totalBytes = localFile.length(),
            direction = TransferDirection.UPLOAD,
            status = TransferStatus.QUEUED
        )

        _transfers.update { it + task }
        processQueue(server)
        return task.id
    }

    fun cancelTransfer(taskId: String) {
        _transfers.update { list ->
            list.map { if (it.id == taskId) it.copy(status = TransferStatus.CANCELLED) else it }
        }
    }

    fun clearCompleted() {
        _transfers.update { list ->
            list.filter { it.status != TransferStatus.COMPLETED && it.status != TransferStatus.CANCELLED }
        }
    }

    @Synchronized
    private fun processQueue(server: ServerConnection) {
        if (isProcessing) return
        isProcessing = true

        scope.launch {
            try {
                while (true) {
                    val nextTask = _transfers.value.firstOrNull { it.status == TransferStatus.QUEUED } ?: break

                    updateTaskStatus(nextTask.id, TransferStatus.RUNNING, startedAt = System.currentTimeMillis())

                    var lastBytes = 0L
                    var lastTime = System.currentTimeMillis()

                    val progressCallback: (Long, Long) -> Unit = { transferred, total ->
                        val now = System.currentTimeMillis()
                        val dt = (now - lastTime) / 1000.0
                        val speed = if (dt > 0.5) {
                            val bytesDiff = transferred - lastBytes
                            val currentSpeed = (bytesDiff / dt).toLong()
                            lastBytes = transferred
                            lastTime = now
                            currentSpeed
                        } else null

                        _transfers.update { list ->
                            list.map { t ->
                                if (t.id == nextTask.id) {
                                    t.copy(
                                        bytesTransferred = transferred,
                                        totalBytes = if (total > 0) total else t.totalBytes,
                                        speedBytesPerSec = speed ?: t.speedBytesPerSec
                                    )
                                } else t
                            }
                        }
                    }

                    val result = when (nextTask.direction) {
                        TransferDirection.DOWNLOAD -> {
                            val destFile = File(nextTask.destinationPath)
                            when (server.protocol) {
                                NetworkProtocol.SMB -> smbManager.downloadFile(server, nextTask.sourcePath, destFile, progressCallback)
                                NetworkProtocol.FTP -> ftpManager.downloadFile(server, nextTask.sourcePath, destFile, progressCallback)
                                NetworkProtocol.WEBDAV -> webDavManager.downloadFile(server, nextTask.sourcePath, destFile, progressCallback)
                                NetworkProtocol.SFTP -> sftpManager.downloadFile(server, nextTask.sourcePath, destFile, progressCallback)
                            }
                        }
                        TransferDirection.UPLOAD -> {
                            val srcFile = File(nextTask.sourcePath)
                            when (server.protocol) {
                                NetworkProtocol.SMB -> smbManager.uploadFile(server, srcFile, nextTask.destinationPath, progressCallback)
                                NetworkProtocol.FTP -> ftpManager.uploadFile(server, srcFile, nextTask.destinationPath, progressCallback)
                                NetworkProtocol.WEBDAV -> webDavManager.uploadFile(server, srcFile, nextTask.destinationPath, progressCallback)
                                NetworkProtocol.SFTP -> sftpManager.uploadFile(server, srcFile, nextTask.destinationPath, progressCallback)
                            }
                        }
                    }

                    if (result.isSuccess) {
                        updateTaskStatus(
                            nextTask.id,
                            TransferStatus.COMPLETED,
                            completedAt = System.currentTimeMillis(),
                            bytesTransferred = nextTask.totalBytes
                        )
                    } else {
                        val errMsg = result.exceptionOrNull()?.message ?: "Transfer failed"
                        updateTaskStatus(
                            nextTask.id,
                            TransferStatus.FAILED,
                            completedAt = System.currentTimeMillis(),
                            errorMessage = errMsg
                        )
                    }
                }
            } finally {
                isProcessing = false
            }
        }
    }

    private fun updateTaskStatus(
        id: String,
        status: TransferStatus,
        startedAt: Long? = null,
        completedAt: Long? = null,
        errorMessage: String? = null,
        bytesTransferred: Long? = null
    ) {
        _transfers.update { list ->
            list.map { t ->
                if (t.id == id) {
                    t.copy(
                        status = status,
                        startedAt = startedAt ?: t.startedAt,
                        completedAt = completedAt ?: t.completedAt,
                        errorMessage = errorMessage ?: t.errorMessage,
                        bytesTransferred = bytesTransferred ?: t.bytesTransferred
                    )
                } else t
            }
        }
    }
}
