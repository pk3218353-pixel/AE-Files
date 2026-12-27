package com.aefiles.es.feature.networkclient.data.cache

import android.content.Context
import com.aefiles.es.core.ui.components.FileTypeClassifier
import com.aefiles.es.feature.networkclient.data.protocol.FtpClientManager
import com.aefiles.es.feature.networkclient.data.protocol.SftpClientManager
import com.aefiles.es.feature.networkclient.data.protocol.SmbClientManager
import com.aefiles.es.feature.networkclient.data.protocol.WebDavClientManager
import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteThumbnailManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val smbManager: SmbClientManager,
    private val ftpManager: FtpClientManager,
    private val webDavManager: WebDavClientManager,
    private val sftpManager: SftpClientManager
) {
    private val cacheDir: File
        get() = File(context.cacheDir, CACHE_DIR_NAME).apply { if (!exists()) mkdirs() }

    private val downloadSemaphore = Semaphore(MAX_CONCURRENT_DOWNLOADS)
    private val failedKeys = ConcurrentHashMap.newKeySet<String>()

    fun getCachedThumbnail(server: ServerConnection, item: RemoteFileItem): File? {
        if (!isEligible(item)) return null
        val key = buildCacheKey(server.id, item.path, item.size, item.lastModified)
        val cached = File(cacheDir, "$key.img")
        return if (cached.exists() && cached.length() > 0L) cached else null
    }

    suspend fun getOrFetchThumbnail(server: ServerConnection, item: RemoteFileItem): File? =
        withContext(Dispatchers.IO) {
            if (!isEligible(item)) return@withContext null

            val key = buildCacheKey(server.id, item.path, item.size, item.lastModified)
            val targetFile = File(cacheDir, "$key.img")
            if (targetFile.exists() && targetFile.length() > 0L) {
                targetFile.setLastModified(System.currentTimeMillis())
                return@withContext targetFile
            }
            if (key in failedKeys) return@withContext null

            downloadSemaphore.withPermit {
                if (targetFile.exists() && targetFile.length() > 0L) {
                    return@withPermit targetFile
                }

                val tempFile = File(cacheDir, "$key.tmp")
                val result = when (server.protocol) {
                    NetworkProtocol.SMB -> smbManager.downloadFile(server, item.path, tempFile) { _, _ -> }
                    NetworkProtocol.FTP -> ftpManager.downloadFile(server, item.path, tempFile) { _, _ -> }
                    NetworkProtocol.WEBDAV -> webDavManager.downloadFile(server, item.path, tempFile) { _, _ -> }
                    NetworkProtocol.SFTP -> sftpManager.downloadFile(server, item.path, tempFile) { _, _ -> }
                }

                if (result.isSuccess && tempFile.exists() && tempFile.length() > 0L) {
                    if (targetFile.exists()) targetFile.delete()
                    val moved = tempFile.renameTo(targetFile)
                    if (!moved) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }
                    trimCacheIfNeeded(cacheDir, MAX_CACHE_BYTES)
                    targetFile
                } else {
                    tempFile.delete()
                    failedKeys.add(key)
                    null
                }
            }
        }

    fun clearFailures() {
        failedKeys.clear()
    }

    companion object {
        private const val CACHE_DIR_NAME = "remote_thumbs"
        private const val MAX_CONCURRENT_DOWNLOADS = 3
        internal const val MAX_IMAGE_BYTES = 12L * 1024L * 1024L
        internal const val MAX_CACHE_BYTES = 50L * 1024L * 1024L

        internal fun isEligible(item: RemoteFileItem): Boolean {
            if (!FileTypeClassifier.supportsRemoteImageThumbnail(item.isDirectory, item.extension, item.name)) {
                return false
            }
            // Skip very large images so browsing LAN shares stays snappy.
            return item.size <= 0L || item.size <= MAX_IMAGE_BYTES
        }

        internal fun buildCacheKey(serverId: String, path: String, size: Long, lastModified: Long): String {
            val raw = "$serverId|$path|$size|$lastModified"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            return digest.take(16).joinToString("") { "%02x".format(it) }
        }

        internal fun trimCacheIfNeeded(dir: File, maxBytes: Long) {
            val files = dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
            var totalSize = files.sumOf { it.length() }
            if (totalSize <= maxBytes) return
            val oldestFirst = files.sortedBy { it.lastModified() }
            for (file in oldestFirst) {
                val len = file.length()
                if (file.delete()) {
                    totalSize -= len
                    if (totalSize <= maxBytes) break
                }
            }
        }
    }
}
