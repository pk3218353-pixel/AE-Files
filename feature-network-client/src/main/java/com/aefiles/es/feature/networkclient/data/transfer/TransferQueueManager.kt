package com.aefiles.es.feature.networkclient.data.transfer

import android.content.Context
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
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

private sealed interface TransferJobSpec {
    data class Download(
        val server: ServerConnection,
        val sourcePath: String,
        val destFile: File,
        val deleteSourceOnSuccess: Boolean = false
    ) : TransferJobSpec

    data class Upload(
        val server: ServerConnection,
        val localFile: File,
        val destRemotePath: String,
        val deleteSourceOnSuccess: Boolean = false
    ) : TransferJobSpec

    data class RemoteToRemote(
        val sourceServer: ServerConnection,
        val sourcePath: String,
        val destServer: ServerConnection,
        val destRemotePath: String,
        val deleteSourceOnSuccess: Boolean = false
    ) : TransferJobSpec
}

@Singleton
class TransferQueueManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val smbManager: SmbClientManager,
    private val ftpManager: FtpClientManager,
    private val webDavManager: WebDavClientManager,
    private val sftpManager: SftpClientManager
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val _transfers = MutableStateFlow<List<TransferTask>>(emptyList())
    val transfers: StateFlow<List<TransferTask>> = _transfers.asStateFlow()

    private val jobSpecs = ConcurrentHashMap<String, TransferJobSpec>()
    private val taskCallbacks = ConcurrentHashMap<String, (Result<Unit>) -> Unit>()

    @Volatile
    private var isProcessing = false

    fun enqueueDownload(
        server: ServerConnection,
        remoteItem: RemoteFileItem,
        targetLocalFolder: File? = null,
        deleteSourceOnSuccess: Boolean = false,
        onCompleted: ((Result<Unit>) -> Unit)? = null
    ): String {
        val destFolder = targetLocalFolder ?: File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "AeTransfers"
        )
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

        jobSpecs[task.id] = TransferJobSpec.Download(
            server = server,
            sourcePath = remoteItem.path,
            destFile = destFile,
            deleteSourceOnSuccess = deleteSourceOnSuccess
        )
        if (onCompleted != null) taskCallbacks[task.id] = onCompleted

        _transfers.update { it + task }
        processQueue()
        return task.id
    }

    fun enqueueUpload(
        server: ServerConnection,
        localFile: File,
        remoteDestFolder: String,
        deleteSourceOnSuccess: Boolean = false,
        onCompleted: ((Result<Unit>) -> Unit)? = null
    ): String {
        val cleanDest = joinRemotePath(remoteDestFolder, localFile.name)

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

        jobSpecs[task.id] = TransferJobSpec.Upload(
            server = server,
            localFile = localFile,
            destRemotePath = cleanDest,
            deleteSourceOnSuccess = deleteSourceOnSuccess
        )
        if (onCompleted != null) taskCallbacks[task.id] = onCompleted

        _transfers.update { it + task }
        processQueue()
        return task.id
    }

    fun enqueueRemoteToRemote(
        sourceServer: ServerConnection,
        sourcePath: String,
        fileName: String,
        fileSize: Long,
        destServer: ServerConnection,
        destRemoteFolder: String,
        deleteSourceOnSuccess: Boolean = false,
        onCompleted: ((Result<Unit>) -> Unit)? = null
    ): String {
        val cleanDest = joinRemotePath(destRemoteFolder, fileName)

        val task = TransferTask(
            serverId = destServer.id,
            serverName = "${sourceServer.name} → ${destServer.name}",
            fileName = fileName,
            sourcePath = sourcePath,
            destinationPath = cleanDest,
            totalBytes = fileSize,
            direction = TransferDirection.UPLOAD,
            status = TransferStatus.QUEUED
        )

        jobSpecs[task.id] = TransferJobSpec.RemoteToRemote(
            sourceServer = sourceServer,
            sourcePath = sourcePath,
            destServer = destServer,
            destRemotePath = cleanDest,
            deleteSourceOnSuccess = deleteSourceOnSuccess
        )
        if (onCompleted != null) taskCallbacks[task.id] = onCompleted

        _transfers.update { it + task }
        processQueue()
        return task.id
    }

    fun cancelTransfer(taskId: String) {
        jobSpecs.remove(taskId)
        taskCallbacks.remove(taskId)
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
    private fun processQueue() {
        if (isProcessing) return
        isProcessing = true

        scope.launch {
            try {
                while (true) {
                    val nextTask = _transfers.value.firstOrNull { it.status == TransferStatus.QUEUED } ?: break
                    val spec = jobSpecs.remove(nextTask.id) ?: continue
                    val callback = taskCallbacks.remove(nextTask.id)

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

                    val result = when (spec) {
                        is TransferJobSpec.Download -> {
                            spec.destFile.parentFile?.mkdirs()
                            val dl = download(spec.server, spec.sourcePath, spec.destFile, progressCallback)
                            if (dl.isSuccess && spec.deleteSourceOnSuccess) {
                                deleteRemote(spec.server, spec.sourcePath, isDir = false)
                            }
                            dl
                        }
                        is TransferJobSpec.Upload -> {
                            val ul = upload(spec.server, spec.localFile, spec.destRemotePath, progressCallback)
                            if (ul.isSuccess && spec.deleteSourceOnSuccess) {
                                spec.localFile.delete()
                            }
                            ul
                        }
                        is TransferJobSpec.RemoteToRemote -> {
                            val relayDir = File(context.cacheDir, "clipboard_relay").apply { mkdirs() }
                            val tempFile = File(relayDir, "${UUID.randomUUID()}_${File(spec.sourcePath).name}")
                            try {
                                val dl = download(spec.sourceServer, spec.sourcePath, tempFile) { read, total ->
                                    progressCallback(read / 2L, total)
                                }
                                if (dl.isFailure) {
                                    dl
                                } else {
                                    val ul = upload(spec.destServer, tempFile, spec.destRemotePath) { written, total ->
                                        val base = if (total > 0) total / 2L else 0L
                                        progressCallback(base + written / 2L, total)
                                    }
                                    if (ul.isSuccess && spec.deleteSourceOnSuccess) {
                                        deleteRemote(spec.sourceServer, spec.sourcePath, isDir = false)
                                    }
                                    ul
                                }
                            } finally {
                                tempFile.delete()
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
                    callback?.invoke(result)
                }
            } finally {
                isProcessing = false
            }
        }
    }

    private suspend fun download(
        server: ServerConnection,
        remotePath: String,
        destFile: File,
        onProgress: (Long, Long) -> Unit
    ): Result<Unit> = when (server.protocol) {
        NetworkProtocol.SMB -> smbManager.downloadFile(server, remotePath, destFile, onProgress)
        NetworkProtocol.FTP -> ftpManager.downloadFile(server, remotePath, destFile, onProgress)
        NetworkProtocol.WEBDAV -> webDavManager.downloadFile(server, remotePath, destFile, onProgress)
        NetworkProtocol.SFTP -> sftpManager.downloadFile(server, remotePath, destFile, onProgress)
    }

    private suspend fun upload(
        server: ServerConnection,
        localFile: File,
        destRemotePath: String,
        onProgress: (Long, Long) -> Unit
    ): Result<Unit> = when (server.protocol) {
        NetworkProtocol.SMB -> smbManager.uploadFile(server, localFile, destRemotePath, onProgress)
        NetworkProtocol.FTP -> ftpManager.uploadFile(server, localFile, destRemotePath, onProgress)
        NetworkProtocol.WEBDAV -> webDavManager.uploadFile(server, localFile, destRemotePath, onProgress)
        NetworkProtocol.SFTP -> sftpManager.uploadFile(server, localFile, destRemotePath, onProgress)
    }

    private suspend fun deleteRemote(
        server: ServerConnection,
        remotePath: String,
        isDir: Boolean
    ): Result<Unit> = when (server.protocol) {
        NetworkProtocol.SMB -> smbManager.delete(server, remotePath, isDir)
        NetworkProtocol.FTP -> ftpManager.delete(server, remotePath, isDir)
        NetworkProtocol.WEBDAV -> webDavManager.delete(server, remotePath)
        NetworkProtocol.SFTP -> sftpManager.delete(server, remotePath, isDir)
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

    companion object {
        internal fun joinRemotePath(folder: String, fileName: String): String {
            val cleanFolder = folder.trim().trimEnd('/')
            val cleanName = fileName.trimStart('/')
            return if (cleanFolder.isBlank() || cleanFolder == "/") {
                "/$cleanName"
            } else {
                "$cleanFolder/$cleanName"
            }
        }
    }
}
