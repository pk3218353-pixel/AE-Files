package com.aefiles.es.feature.networkclient.data.protocol

import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import com.rapid7.client.dcerpc.mssrvs.ServerService
import com.rapid7.client.dcerpc.transport.SMBTransportFactories
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.EnumSet
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmbClientManager @Inject constructor() {

    private val smbConfig = SmbConfig.builder()
        .withTimeout(15, TimeUnit.SECONDS)
        .withSoTimeout(20, TimeUnit.SECONDS)
        .withMultiProtocolNegotiate(true)
        .withSigningRequired(false)
        .build()

    private val client = SMBClient(smbConfig)

    private val commonShareCandidates = listOf(
        // Linux Samba common names
        "share", "shared", "sambashare", "samba", "linuxshare", "storage", "media", "data", "files", "public",
        "nas", "hdd", "ssd", "backup", "sharedfolder", "shared_folder", "downloads", "documents", "movies", "music", "photos",
        "home", "srv", "var", "smb", "shared_files", "sharedfolders", "pi", "ubuntu", "media_share",
        // Windows common names
        "Users", "Public", "Shared", "Documents", "Downloads", "Media", "Music", "Pictures", "Videos", "Storage", "Disk",
        "C$", "D$", "E$", "F$", "C", "D", "E", "F"
    )

    private fun connectToHost(server: ServerConnection): Connection {
        val portsToTry = when {
            server.port > 0 && server.port != 445 && server.port != 139 -> listOf(server.port)
            server.port == 139 -> listOf(139, 445)
            else -> listOf(445)
        }
        var lastEx: Exception? = null
        for (p in portsToTry) {
            try {
                return client.connect(server.host, p)
            } catch (e: Exception) {
                lastEx = e
            }
        }
        throw lastEx ?: Exception("Unable to connect to SMB server at ${server.host}:${server.port}")
    }

    private fun resolveShareAndPath(server: ServerConnection, remotePath: String): Pair<String, String> {
        val clean = remotePath.trim('/')

        if (server.shareName.isNotBlank()) {
            val share = server.shareName.trim('/')
            val pathInsideShare = if (clean == share) {
                ""
            } else if (clean.startsWith(share + "/")) {
                clean.removePrefix(share + "/").replace('/', '\\')
            } else if (clean.isBlank()) {
                ""
            } else {
                clean.replace('/', '\\')
            }
            return Pair(share, pathInsideShare)
        }

        if (clean.isBlank()) {
            return Pair("", "")
        }

        val firstSlash = clean.indexOf('/')
        return if (firstSlash == -1) {
            val share = clean
            Pair(share, "")
        } else {
            val share = clean.substring(0, firstSlash)
            val pathInsideShare = clean.substring(firstSlash + 1).replace('/', '\\')
            Pair(share, pathInsideShare)
        }
    }

    private fun authenticateSession(connection: Connection, server: ServerConnection): Session {
        val useGuestOrAnon = server.anonymous || (server.username.isBlank() && server.password.isBlank())
        if (useGuestOrAnon) {
            return try {
                connection.authenticate(AuthenticationContext.guest())
            } catch (guestEx: Exception) {
                try {
                    connection.authenticate(AuthenticationContext.anonymous())
                } catch (_: Exception) {
                    throw guestEx
                }
            }
        }

        val domain = if (server.username.contains('\\')) {
            server.username.substringBefore('\\')
        } else if (server.username.contains('/')) {
            server.username.substringBefore('/')
        } else null
        val actualUser = if (server.username.contains('\\')) {
            server.username.substringAfter('\\')
        } else if (server.username.contains('/')) {
            server.username.substringAfter('/')
        } else server.username

        return connection.authenticate(
            AuthenticationContext(actualUser, server.password.toCharArray(), domain ?: "")
        )
    }

    private fun enumerateSharesViaRpc(session: Session): Pair<List<String>, Exception?> {
        return try {
            val transport = SMBTransportFactories.SRVSVC.getTransport(session)
            val serverService = ServerService(transport)
            val shares = serverService.shares0
            val list = shares.mapNotNull { info ->
                val name = info.netName?.trim() ?: ""
                if (name.isNotBlank() &&
                    !name.equals("IPC$", ignoreCase = true) &&
                    !name.equals("ADMIN$", ignoreCase = true)
                ) {
                    name
                } else null
            }
            list to null
        } catch (e: Exception) {
            emptyList<String>() to e
        }
    }

    suspend fun testConnection(server: ServerConnection): Result<Unit> = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var session: Session? = null
        try {
            connection = connectToHost(server)
            session = authenticateSession(connection, server)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { session?.close() } catch (ignored: Exception) {}
            try { connection?.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun listDirectory(server: ServerConnection, remotePath: String): Result<List<RemoteFileItem>> =
        withContext(Dispatchers.IO) {
            var connection: Connection? = null
            var session: Session? = null
            var share: DiskShare? = null
            try {
                connection = connectToHost(server)
                session = authenticateSession(connection, server)

                val (shareName, subPath) = resolveShareAndPath(server, remotePath)

                // If user is at root "/" and no explicit share is chosen, enumerate available shares
                if (shareName.isBlank()) {
                    val availableShares = LinkedHashSet<String>()
                    val activeSession = session

                    // 1. Try RPC NetShareEnum (Works for both Linux Samba and Windows)
                    val (rpcShares, rpcError) = enumerateSharesViaRpc(activeSession)
                    availableShares.addAll(rpcShares)

                    // 2. If user provided a username, test username as share name (Linux Samba [homes])
                    if (server.username.isNotBlank()) {
                        val userShare = server.username.substringAfter('\\').substringAfter('/')
                        if (userShare.isNotBlank()) {
                            try {
                                val s = activeSession.connectShare(userShare) as? DiskShare
                                if (s != null) {
                                    s.close()
                                    availableShares.add(userShare)
                                }
                            } catch (ignored: Exception) {}
                        }
                    }

                    // 3. If RPC found nothing, probe common share names concurrently
                    if (availableShares.isEmpty()) {
                        val candidatesToTest = (if (server.username.isNotBlank()) listOf(server.username) else emptyList()) + commonShareCandidates
                        val tested = candidatesToTest.distinct().map { candidate ->
                            async {
                                try {
                                    val s = activeSession.connectShare(candidate) as? DiskShare
                                    if (s != null) {
                                        s.close()
                                        candidate
                                    } else null
                                } catch (e: Exception) {
                                    null
                                }
                            }
                        }.awaitAll().filterNotNull()

                        availableShares.addAll(tested)
                    }

                    // 4. Return an explicit error instead of fake hardcoded shares when enumeration fails
                    if (availableShares.isEmpty()) {
                        val hint = if (server.anonymous) {
                            "Guest login may be blocked or no shares are public. Tap Edit / Sign In to add credentials or a Share Name."
                        } else {
                            "No accessible SMB shares found on ${server.host}:${server.port}. Check Share Name or user permissions."
                        }
                        val detail = rpcError?.localizedMessage?.let { " ($it)" } ?: ""
                        return@withContext Result.failure(Exception("$hint$detail"))
                    }

                    val items = availableShares.map { name ->
                        RemoteFileItem(
                            id = server.id + "_share_" + name,
                            name = name,
                            path = "/" + name,
                            isDirectory = true,
                            size = 0L,
                            lastModified = System.currentTimeMillis(),
                            formattedSize = "Share Folder",
                            permissions = "drwxr-xr-x",
                            protocol = NetworkProtocol.SMB,
                            serverId = server.id
                        )
                    }

                    return@withContext Result.success(items)
                }

                // Connect to specific share
                share = session.connectShare(shareName) as DiskShare

                val smbFiles = share.list(if (subPath.isBlank()) "" else subPath)

                val items = smbFiles
                    .filter { it.fileName != "." && it.fileName != ".." }
                    .map { info ->
                        val isDir = (info.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value) != 0L
                        val name = info.fileName
                        val fullPath = if (remotePath.isBlank() || remotePath == "/") {
                            "/" + shareName + "/" + name
                        } else if (remotePath == "/" + shareName || remotePath == shareName) {
                            "/" + shareName + "/" + name
                        } else {
                            remotePath.trimEnd('/') + "/" + name
                        }
                        val size = if (isDir) 0L else info.endOfFile
                        val lastMod = info.lastWriteTime.toEpochMillis()

                        RemoteFileItem(
                            id = server.id + "_" + fullPath,
                            name = name,
                            path = fullPath,
                            isDirectory = isDir,
                            size = size,
                            lastModified = lastMod,
                            formattedSize = if (isDir) "Folder" else RemoteFileItem.formatFileSize(size),
                            permissions = if (isDir) "0755" else "0644",
                            protocol = NetworkProtocol.SMB,
                            serverId = server.id
                        )
                    }

                Result.success(items)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                try { share?.close() } catch (ignored: Exception) {}
                try { session?.close() } catch (ignored: Exception) {}
                try { connection?.close() } catch (ignored: Exception) {}
            }
        }

    fun streamRange(
        server: ServerConnection,
        remotePath: String,
        startOffset: Long,
        length: Long,
        outputStream: java.io.OutputStream
    ) {
        var connection: Connection? = null
        var session: Session? = null
        var share: DiskShare? = null
        try {
            connection = connectToHost(server)
            session = authenticateSession(connection, server)
            val (shareName, subPath) = resolveShareAndPath(server, remotePath)
            if (shareName.isBlank()) throw IllegalArgumentException("Cannot stream root share folder")
            share = session.connectShare(shareName) as DiskShare
            share.openFile(
                subPath,
                EnumSet.of(AccessMask.GENERIC_READ),
                null,
                SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OPEN,
                null
            ).use { file ->
                val buffer = ByteArray(64 * 1024)
                var currentOffset = startOffset.coerceAtLeast(0L)
                var remaining = length
                while (remaining != 0L) {
                    val toRead = if (remaining > 0L) {
                        minOf(buffer.size.toLong(), remaining).toInt()
                    } else {
                        buffer.size
                    }
                    val bytesRead = file.read(buffer, currentOffset, 0, toRead)
                    if (bytesRead <= 0) break
                    outputStream.write(buffer, 0, bytesRead)
                    currentOffset += bytesRead
                    if (remaining > 0L) remaining -= bytesRead
                }
                outputStream.flush()
            }
        } finally {
            try { share?.close() } catch (_: Exception) {}
            try { session?.close() } catch (_: Exception) {}
            try { connection?.close() } catch (_: Exception) {}
        }
    }

    suspend fun downloadFile(
        server: ServerConnection,
        remotePath: String,
        localDestFile: File,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var session: Session? = null
        var share: DiskShare? = null
        try {
            connection = connectToHost(server)
            session = authenticateSession(connection, server)

            val (shareName, subPath) = resolveShareAndPath(server, remotePath)
            if (shareName.isBlank()) {
                return@withContext Result.failure(Exception("Cannot download root share folder"))
            }

            share = session.connectShare(shareName) as DiskShare

            share.openFile(
                subPath,
                EnumSet.of(AccessMask.GENERIC_READ),
                null,
                SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OPEN,
                null
            ).use { file ->
                val totalBytes = file.fileInformation.standardInformation.endOfFile
                file.inputStream.use { inputStream ->
                    FileOutputStream(localDestFile).use { outputStream ->
                        val buffer = ByteArray(64 * 1024)
                        var bytesRead: Int
                        var totalRead = 0L

                        while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                            outputStream.write(buffer, 0, bytesRead)
                            totalRead += bytesRead
                            onProgress(totalRead, totalBytes)
                        }

                        outputStream.flush()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { share?.close() } catch (ignored: Exception) {}
            try { session?.close() } catch (ignored: Exception) {}
            try { connection?.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun uploadFile(
        server: ServerConnection,
        localFile: File,
        remoteDestPath: String,
        onProgress: (bytesWritten: Long, totalBytes: Long) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var session: Session? = null
        var share: DiskShare? = null
        try {
            connection = connectToHost(server)
            session = authenticateSession(connection, server)

            val (shareName, subPath) = resolveShareAndPath(server, remoteDestPath)
            if (shareName.isBlank()) {
                return@withContext Result.failure(Exception("Cannot upload directly to server root. Please open a share folder first."))
            }

            share = session.connectShare(shareName) as DiskShare

            share.openFile(
                subPath,
                EnumSet.of(AccessMask.GENERIC_WRITE, AccessMask.GENERIC_READ),
                null,
                SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OVERWRITE_IF,
                null
            ).use { file ->
                val totalBytes = localFile.length()
                FileInputStream(localFile).use { inputStream ->
                    file.outputStream.use { outputStream ->
                        val buffer = ByteArray(64 * 1024)
                        var bytesRead: Int
                        var totalWritten = 0L

                        while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                            outputStream.write(buffer, 0, bytesRead)
                            totalWritten += bytesRead
                            onProgress(totalWritten, totalBytes)
                        }

                        outputStream.flush()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { share?.close() } catch (ignored: Exception) {}
            try { session?.close() } catch (ignored: Exception) {}
            try { connection?.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun createDirectory(server: ServerConnection, remotePath: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            var connection: Connection? = null
            var session: Session? = null
            var share: DiskShare? = null
            try {
                connection = connectToHost(server)
                session = authenticateSession(connection, server)

                val (shareName, subPath) = resolveShareAndPath(server, remotePath)
                if (shareName.isBlank()) {
                    return@withContext Result.failure(Exception("Cannot create share on root level directly."))
                }

                share = session.connectShare(shareName) as DiskShare
                share.mkdir(subPath)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                try { share?.close() } catch (ignored: Exception) {}
                try { session?.close() } catch (ignored: Exception) {}
                try { connection?.close() } catch (ignored: Exception) {}
            }
        }

    suspend fun delete(server: ServerConnection, remotePath: String, isDir: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            var connection: Connection? = null
            var session: Session? = null
            var share: DiskShare? = null
            try {
                connection = connectToHost(server)
                session = authenticateSession(connection, server)

                val (shareName, subPath) = resolveShareAndPath(server, remotePath)
                if (shareName.isBlank()) {
                    return@withContext Result.failure(Exception("Cannot delete root share folder."))
                }

                share = session.connectShare(shareName) as DiskShare

                if (isDir) {
                    share.rmdir(subPath, true)
                } else {
                    share.rm(subPath)
                }
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                try { share?.close() } catch (ignored: Exception) {}
                try { session?.close() } catch (ignored: Exception) {}
                try { connection?.close() } catch (ignored: Exception) {}
            }
        }
}
