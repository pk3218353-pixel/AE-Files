package com.aefiles.es.feature.networkclient.data.protocol

import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTPReply
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FtpClientManager @Inject constructor() {

    private fun connect(server: ServerConnection): FTPClient {
        val ftp = FTPClient()
        ftp.controlEncoding = "UTF-8"
        ftp.setDefaultTimeout(8000)
        ftp.setConnectTimeout(8000)
        ftp.setDataTimeout(Duration.ofMillis(15000))
        ftp.connect(server.host, server.port)

        val reply = ftp.replyCode
        if (!FTPReply.isPositiveCompletion(reply)) {
            ftp.disconnect()
            throw Exception("FTP server refused connection with code $reply")
        }

        val user = if (server.anonymous) "anonymous" else server.username
        val pass = if (server.anonymous) "anonymous@aefiles.es" else server.password

        val loggedIn = ftp.login(user, pass)
        if (!loggedIn) {
            ftp.disconnect()
            throw Exception("FTP authentication failed for user '$user'")
        }

        ftp.enterLocalPassiveMode()
        ftp.setFileType(FTP.BINARY_FILE_TYPE)
        return ftp
    }

    suspend fun testConnection(server: ServerConnection): Result<Unit> = withContext(Dispatchers.IO) {
        var ftp: FTPClient? = null
        try {
            ftp = connect(server)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { ftp?.disconnect() } catch (ignored: Exception) {}
        }
    }

    suspend fun listDirectory(server: ServerConnection, remotePath: String): Result<List<RemoteFileItem>> =
        withContext(Dispatchers.IO) {
            var ftp: FTPClient? = null
            try {
                ftp = connect(server)
                val cleanPath = if (remotePath.isBlank()) "/" else remotePath
                val rawFiles = if (cleanPath == "/") {
                    val listed = ftp.listFiles()
                    if (listed.isNullOrEmpty()) ftp.listFiles("/") else listed
                } else {
                    val listed = ftp.listFiles(cleanPath)
                    if (listed.isNullOrEmpty() && ftp.changeWorkingDirectory(cleanPath)) {
                        ftp.listFiles()
                    } else {
                        listed
                    }
                }
                val files = rawFiles ?: emptyArray()

                val items = files
                    .filter { it.name != "." && it.name != ".." }
                    .map { f ->
                        val isDir = f.isDirectory
                        val name = f.name
                        val fullPath = if (cleanPath == "/") "/$name" else "$cleanPath/$name"
                        val size = if (isDir) 0L else f.size
                        val lastMod = f.timestamp?.timeInMillis ?: 0L

                        RemoteFileItem(
                            id = "${server.id}_$fullPath",
                            name = name,
                            path = fullPath,
                            isDirectory = isDir,
                            size = size,
                            lastModified = lastMod,
                            formattedSize = if (isDir) "Folder" else RemoteFileItem.formatFileSize(size),
                            permissions = if (isDir) "0755" else "0644",
                            protocol = NetworkProtocol.FTP,
                            serverId = server.id
                        )
                    }
                Result.success(items)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                try { ftp?.disconnect() } catch (ignored: Exception) {}
            }
        }

    fun streamRange(
        server: ServerConnection,
        remotePath: String,
        startOffset: Long,
        length: Long,
        outputStream: java.io.OutputStream
    ) {
        var ftp: FTPClient? = null
        try {
            ftp = connect(server)
            if (startOffset > 0L) {
                ftp.restartOffset = startOffset
            }
            val inputStream = ftp.retrieveFileStream(remotePath)
                ?: throw Exception("Could not stream remote file '$remotePath'")
            inputStream.use { input ->
                val buffer = ByteArray(64 * 1024)
                var remaining = length
                while (remaining != 0L) {
                    val toRead = if (remaining > 0L) {
                        minOf(buffer.size.toLong(), remaining).toInt()
                    } else {
                        buffer.size
                    }
                    val bytesRead = input.read(buffer, 0, toRead)
                    if (bytesRead == -1) break
                    outputStream.write(buffer, 0, bytesRead)
                    if (remaining > 0L) remaining -= bytesRead
                }
                outputStream.flush()
            }
        } finally {
            try { ftp?.disconnect() } catch (_: Exception) {}
        }
    }

    suspend fun downloadFile(
        server: ServerConnection,
        remotePath: String,
        localDestFile: File,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var ftp: FTPClient? = null
        try {
            ftp = connect(server)
            val inputStream = ftp.retrieveFileStream(remotePath)
                ?: throw Exception("Could not retrieve remote file '$remotePath'")

            inputStream.use { input ->
                FileOutputStream(localDestFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var bytesRead: Int
                    var totalRead = 0L

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalRead += bytesRead
                        onProgress(totalRead, 0L)
                    }

                    output.flush()
                }
            }
            if (!ftp.completePendingCommand()) {
                throw Exception("FTP download did not complete cleanly for '$remotePath'")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { ftp?.disconnect() } catch (ignored: Exception) {}
        }
    }

    suspend fun uploadFile(
        server: ServerConnection,
        localFile: File,
        remoteDestPath: String,
        onProgress: (bytesWritten: Long, totalBytes: Long) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var ftp: FTPClient? = null
        try {
            ftp = connect(server)
            val outputStream = ftp.storeFileStream(remoteDestPath)
                ?: throw Exception("Could not store remote file at '$remoteDestPath'")

            val totalBytes = localFile.length()
            FileInputStream(localFile).use { input ->
                outputStream.use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var bytesRead: Int
                    var totalWritten = 0L

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalWritten += bytesRead
                        onProgress(totalWritten, totalBytes)
                    }

                    output.flush()
                }
            }
            if (!ftp.completePendingCommand()) {
                throw Exception("FTP upload did not complete cleanly for '$remoteDestPath'")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { ftp?.disconnect() } catch (ignored: Exception) {}
        }
    }

    suspend fun createDirectory(server: ServerConnection, remotePath: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            var ftp: FTPClient? = null
            try {
                ftp = connect(server)
                val created = ftp.makeDirectory(remotePath)
                if (!created) throw Exception("Failed to create remote directory '$remotePath'")
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                try { ftp?.disconnect() } catch (ignored: Exception) {}
            }
        }

    suspend fun delete(server: ServerConnection, remotePath: String, isDir: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            var ftp: FTPClient? = null
            try {
                ftp = connect(server)
                val deleted = if (isDir) ftp.removeDirectory(remotePath) else ftp.deleteFile(remotePath)
                if (!deleted) throw Exception("Failed to delete remote item '$remotePath'")
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                try { ftp?.disconnect() } catch (ignored: Exception) {}
            }
        }
}
