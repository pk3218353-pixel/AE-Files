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

                val cleanReq = java.net.URLDecoder.decode(
                    reqUrl.substringAfter("://${server.host}:${server.port}").trimEnd('/'),
                    "UTF-8"
                )

                val items = resources
                    .filter { res ->
                        val rawPath = (res.path ?: "").trimEnd('/')
                        val resPath = try {
                            java.net.URLDecoder.decode(rawPath, "UTF-8")
                        } catch (_: Exception) {
                            rawPath
                        }
                        val derivedName = res.name.ifBlank { resPath.substringAfterLast('/') }
                        resPath != cleanReq && derivedName.isNotBlank()
                    }
                    .map { res ->
                        val isDir = res.isDirectory
                        val rawPath = (res.path ?: "").trimEnd('/')
                        val decodedPath = try {
                            java.net.URLDecoder.decode(rawPath, "UTF-8")
                        } catch (_: Exception) {
                            rawPath
                        }
                        val name = res.name.ifBlank { decodedPath.substringAfterLast('/') }
                        val fullPath = if (remotePath.isBlank() || remotePath == "/") "/$name" else "${remotePath.trimEnd('/')}/$name"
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

    fun streamRange(
        server: ServerConnection,
        remotePath: String,
        startOffset: Long,
        length: Long,
        outputStream: java.io.OutputStream
    ) {
        val url = java.net.URL(buildUrl(server, remotePath))
        val conn = url.openConnection() as java.net.HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 20_000
            conn.requestMethod = "GET"
            if (!server.anonymous && server.username.isNotBlank()) {
                val creds = "${server.username}:${server.password}".toByteArray(Charsets.UTF_8)
                val encoded = android.util.Base64.encodeToString(creds, android.util.Base64.NO_WRAP)
                conn.setRequestProperty("Authorization", "Basic $encoded")
            }
            if (startOffset > 0L || length > 0L) {
                val rangeValue = if (length > 0L) {
                    "bytes=$startOffset-${startOffset + length - 1L}"
                } else {
                    "bytes=$startOffset-"
                }
                conn.setRequestProperty("Range", rangeValue)
            }
            conn.inputStream.use { input ->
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
            conn.disconnect()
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
