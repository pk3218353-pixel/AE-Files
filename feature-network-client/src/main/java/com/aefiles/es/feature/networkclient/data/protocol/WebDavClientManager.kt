package com.aefiles.es.feature.networkclient.data.protocol

import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import com.thegrizzlylabs.sardineandroid.DavResource
import com.thegrizzlylabs.sardineandroid.Sardine
import com.thegrizzlylabs.sardineandroid.impl.OkHttpSardine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WebDavClientManager @Inject constructor() {

    private fun getSardine(server: ServerConnection): Sardine {
        val sardine = OkHttpSardine()
        if (!server.anonymous) {
            sardine.setCredentials(server.username, server.password)
        }
        return sardine
    }

    private fun buildUrl(server: ServerConnection, remotePath: String): String {
        val scheme = if (server.isSecured) "https" else "http"
        val basePath = server.basePath.trimEnd('/')
        val relPath = remotePath.trimStart('/')
        val path = if (relPath.isBlank()) basePath else if (basePath.isBlank()) "/$relPath" else "$basePath/$relPath"
        val fullPath = if (path.startsWith("/")) path else "/$path"
        return "$scheme://${server.host}:${server.port}$fullPath"
    }

    suspend fun testConnection(server: ServerConnection): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val sardine = getSardine(server)
            val url = buildUrl(server, "")
            val target = if (url.endsWith("/")) url else "$url/"
            sardine.list(target, 0)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun listDirectory(server: ServerConnection, remotePath: String): Result<List<RemoteFileItem>> =
        withContext(Dispatchers.IO) {
            try {
                val sardine = getSardine(server)
                val url = buildUrl(server, remotePath)
                val reqUrl = if (url.endsWith("/")) url else "$url/"
                val resources: List<DavResource> = sardine.list(reqUrl, 1)

                val cleanReq = reqUrl.substringAfter("://${server.host}:${server.port}").trimEnd('/')

                val items = resources
                    .filter { res ->
                        val resPath = (res.path ?: "").trimEnd('/')
                        resPath != cleanReq && res.name.isNotBlank()
                    }
                    .map { res ->
                        val isDir = res.isDirectory
                        val name = res.name.ifBlank { (res.path ?: "").trimEnd('/').substringAfterLast('/') }
                        val fullPath = if (remotePath.isBlank() || remotePath == "/") "/$name" else "$remotePath/$name"
                        val size = if (isDir) 0L else (res.contentLength ?: 0L)
                        val lastMod = res.modified?.time ?: 0L

                        RemoteFileItem(
                            id = "${server.id}_$fullPath",
                            name = name,
                            path = fullPath,
                            isDirectory = isDir,
                            size = size,
                            lastModified = lastMod,
                            formattedSize = if (isDir) "Folder" else RemoteFileItem.formatFileSize(size),
                            permissions = if (isDir) "0755" else "0644",
                            protocol = NetworkProtocol.WEBDAV,
                            serverId = server.id
                        )
                    }
                Result.success(items)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun downloadFile(
        server: ServerConnection,
        remotePath: String,
        localDestFile: File,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val sardine = getSardine(server)
            val url = buildUrl(server, remotePath)
            sardine.get(url).use { inputStream ->
                FileOutputStream(localDestFile).use { outputStream ->
                    val buffer = ByteArray(64 * 1024)
                    var bytesRead: Int
                    var totalRead = 0L

                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        outputStream.write(buffer, 0, bytesRead)
                        totalRead += bytesRead
                        onProgress(totalRead, 0L)
                    }

                    outputStream.flush()
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadFile(
        server: ServerConnection,
        localFile: File,
        remoteDestPath: String,
        onProgress: (bytesWritten: Long, totalBytes: Long) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val sardine = getSardine(server)
            val url = buildUrl(server, remoteDestPath)
            val totalBytes = localFile.length()
            
            sardine.put(url, localFile, "application/octet-stream")
            onProgress(totalBytes, totalBytes)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createDirectory(server: ServerConnection, remotePath: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val sardine = getSardine(server)
                val url = buildUrl(server, remotePath)
                val targetUrl = if (url.endsWith("/")) url else "$url/"
                sardine.createDirectory(targetUrl)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun delete(server: ServerConnection, remotePath: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val sardine = getSardine(server)
                val url = buildUrl(server, remotePath)
                sardine.delete(url)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
