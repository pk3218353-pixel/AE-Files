package com.aefiles.es.feature.networkclient.data.protocol

import android.content.Context
import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.common.SecurityUtils
import net.schmizz.sshj.sftp.FileMode
import net.schmizz.sshj.sftp.OpenMode
import net.schmizz.sshj.transport.verification.HostKeyVerifier
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.PublicKey
import java.util.EnumSet
import java.util.Properties
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SftpClientManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val knownHostsFile: File
        get() = File(context.filesDir, KNOWN_HOSTS_FILE_NAME)

    private fun connectAndAuth(server: ServerConnection): SSHClient {
        val ssh = SSHClient()
        ssh.connectTimeout = 10_000
        ssh.timeout = 20_000
        ssh.addHostKeyVerifier(createTofuVerifier(knownHostsFile))
        ssh.connect(server.host, server.port)

        if (server.username.isBlank()) {
            ssh.disconnect()
            throw IllegalArgumentException("SFTP requires a username")
        }
        ssh.authPassword(server.username, server.password)
        return ssh
    }

    suspend fun testConnection(server: ServerConnection): Result<Unit> = withContext(Dispatchers.IO) {
        var ssh: SSHClient? = null
        try {
            ssh = connectAndAuth(server)
            ssh.newSFTPClient().use { sftp ->
                val target = resolveRemotePath(server.basePath, "")
                sftp.ls(target)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { ssh?.disconnect() } catch (_: Exception) {}
        }
    }

    suspend fun listDirectory(server: ServerConnection, remotePath: String): Result<List<RemoteFileItem>> =
        withContext(Dispatchers.IO) {
            var ssh: SSHClient? = null
            try {
                ssh = connectAndAuth(server)
                ssh.newSFTPClient().use { sftp ->
                    val targetPath = resolveRemotePath(server.basePath, remotePath)
                    val entries = sftp.ls(targetPath)
                    val items = entries
                        .filter { it.name != "." && it.name != ".." }
                        .map { entry ->
                            val attrs = entry.attributes
                            val isDir = attrs.type == FileMode.Type.DIRECTORY
                            val childPath = if (targetPath == "/") "/${entry.name}" else "${targetPath.trimEnd('/')}/${entry.name}"
                            val size = if (isDir) 0L else attrs.size
                            RemoteFileItem(
                                id = "${server.id}_$childPath",
                                name = entry.name,
                                path = childPath,
                                isDirectory = isDir,
                                size = size,
                                lastModified = attrs.mtime * 1000L,
                                formattedSize = if (isDir) "Folder" else RemoteFileItem.formatFileSize(size),
                                permissions = if (isDir) "0755" else "0644",
                                protocol = NetworkProtocol.SFTP,
                                serverId = server.id
                            )
                        }
                        .sortedWith(compareByDescending<RemoteFileItem> { it.isDirectory }.thenBy { it.name.lowercase() })
                    Result.success(items)
                }
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                try { ssh?.disconnect() } catch (_: Exception) {}
            }
        }

    fun streamRange(
        server: ServerConnection,
        remotePath: String,
        startOffset: Long,
        length: Long,
        outputStream: java.io.OutputStream
    ) {
        var ssh: SSHClient? = null
        try {
            ssh = connectAndAuth(server)
            ssh.newSFTPClient().use { sftp ->
                val resolved = resolveRemotePath(server.basePath, remotePath)
                sftp.open(resolved, EnumSet.of(OpenMode.READ)).use { remoteFile ->
                    val buffer = ByteArray(64 * 1024)
                    var currentOffset = startOffset.coerceAtLeast(0L)
                    var remaining = length
                    while (remaining != 0L) {
                        val toRead = if (remaining > 0L) {
                            minOf(buffer.size.toLong(), remaining).toInt()
                        } else {
                            buffer.size
                        }
                        val bytesRead = remoteFile.read(currentOffset, buffer, 0, toRead)
                        if (bytesRead <= 0) break
                        outputStream.write(buffer, 0, bytesRead)
                        currentOffset += bytesRead
                        if (remaining > 0L) remaining -= bytesRead
                    }
                    outputStream.flush()
                }
            }
        } finally {
            try { ssh?.disconnect() } catch (_: Exception) {}
        }
    }

    suspend fun downloadFile(
        server: ServerConnection,
        remotePath: String,
        localDestFile: File,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var ssh: SSHClient? = null
        try {
            ssh = connectAndAuth(server)
            ssh.newSFTPClient().use { sftp ->
                val resolved = resolveRemotePath(server.basePath, remotePath)
                val attrs = sftp.stat(resolved)
                val totalBytes = attrs.size
                sftp.open(resolved, EnumSet.of(OpenMode.READ)).use { remoteFile ->
                    remoteFile.ReadAheadRemoteFileInputStream(16).use { input ->
                        FileOutputStream(localDestFile).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var read: Int
                            var totalRead = 0L
                            while (input.read(buffer).also { read = it } != -1) {
                                output.write(buffer, 0, read)
                                totalRead += read
                                onProgress(totalRead, totalBytes)
                            }
                            output.flush()
                        }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { ssh?.disconnect() } catch (_: Exception) {}
        }
    }

    suspend fun uploadFile(
        server: ServerConnection,
        localFile: File,
        remoteDestPath: String,
        onProgress: (bytesWritten: Long, totalBytes: Long) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var ssh: SSHClient? = null
        try {
            ssh = connectAndAuth(server)
            ssh.newSFTPClient().use { sftp ->
                val resolved = resolveRemotePath(server.basePath, remoteDestPath)
                val totalBytes = localFile.length()
                sftp.open(resolved, EnumSet.of(OpenMode.WRITE, OpenMode.CREAT, OpenMode.TRUNC)).use { remoteFile ->
                    remoteFile.RemoteFileOutputStream().use { output ->
                        FileInputStream(localFile).use { input ->
                            val buffer = ByteArray(64 * 1024)
                            var read: Int
                            var totalWritten = 0L
                            while (input.read(buffer).also { read = it } != -1) {
                                output.write(buffer, 0, read)
                                totalWritten += read
                                onProgress(totalWritten, totalBytes)
                            }
                            output.flush()
                        }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { ssh?.disconnect() } catch (_: Exception) {}
        }
    }

    suspend fun createDirectory(server: ServerConnection, remotePath: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            var ssh: SSHClient? = null
            try {
                ssh = connectAndAuth(server)
                ssh.newSFTPClient().use { sftp ->
                    sftp.mkdirs(resolveRemotePath(server.basePath, remotePath))
                }
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                try { ssh?.disconnect() } catch (_: Exception) {}
            }
        }

    suspend fun delete(server: ServerConnection, remotePath: String, isDir: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            var ssh: SSHClient? = null
            try {
                ssh = connectAndAuth(server)
                ssh.newSFTPClient().use { sftp ->
                    val resolved = resolveRemotePath(server.basePath, remotePath)
                    if (isDir) sftp.rmdir(resolved) else sftp.rm(resolved)
                }
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                try { ssh?.disconnect() } catch (_: Exception) {}
            }
        }

    companion object {
        private const val KNOWN_HOSTS_FILE_NAME = "sftp_known_hosts.properties"

        internal fun resolveRemotePath(basePath: String, remotePath: String): String {
            val cleanBase = basePath.trim().trimEnd('/').ifBlank { "/" }
            val cleanRel = remotePath.trim()
            if (cleanRel.isBlank() || cleanRel == "/") return cleanBase
            return if (cleanRel.startsWith("/")) cleanRel else "$cleanBase/${cleanRel.trimStart('/')}"
        }

        /**
         * Trust-On-First-Use (TOFU) host key verifier: pins each host:port fingerprint
         * on first connection and rejects subsequent mismatches to prevent MITM attacks.
         */
        internal fun createTofuVerifier(storeFile: File): HostKeyVerifier = object : HostKeyVerifier {
            override fun verify(hostname: String, port: Int, key: PublicKey): Boolean {
                val hostId = "$hostname:$port"
                val fingerprint = SecurityUtils.getFingerprint(key)
                return synchronized(storeFile) {
                    val props = Properties()
                    if (storeFile.exists()) {
                        FileInputStream(storeFile).use { props.load(it) }
                    }
                    val existing = props.getProperty(hostId)
                    if (existing == null) {
                        storeFile.parentFile?.mkdirs()
                        props.setProperty(hostId, fingerprint)
                        FileOutputStream(storeFile).use { props.store(it, "AeFiles SFTP TOFU Known Hosts") }
                        true
                    } else {
                        existing == fingerprint
                    }
                }
            }

            override fun findExistingAlgorithms(hostname: String, port: Int): List<String> = emptyList()
        }
    }
}
