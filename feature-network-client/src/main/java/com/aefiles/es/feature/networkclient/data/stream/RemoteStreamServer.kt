package com.aefiles.es.feature.networkclient.data.stream

import com.aefiles.es.feature.networkclient.data.protocol.FtpClientManager
import com.aefiles.es.feature.networkclient.data.protocol.SftpClientManager
import com.aefiles.es.feature.networkclient.data.protocol.SmbClientManager
import com.aefiles.es.feature.networkclient.data.protocol.WebDavClientManager
import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton

data class StreamSession(
    val token: String,
    val server: ServerConnection,
    val item: RemoteFileItem,
    val mimeType: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class ByteRangeResult(
    val start: Long,
    val endInclusive: Long,
    val isPartial: Boolean
) {
    val contentLength: Long get() = (endInclusive - start) + 1L
}

/**
 * Lightweight loopback-only HTTP proxy (127.0.0.1) with HTTP Range support so ExoPlayer,
 * Coil, and viewers can stream remote SMB/FTP/SFTP/WebDAV files directly without downloading them.
 */
@Singleton
class RemoteStreamServer @Inject constructor(
    private val smbManager: SmbClientManager,
    private val ftpManager: FtpClientManager,
    private val webDavManager: WebDavClientManager,
    private val sftpManager: SftpClientManager
) {
    private val sessions = ConcurrentHashMap<String, StreamSession>()
    private val executor = Executors.newCachedThreadPool()
    private val secureRandom = SecureRandom()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var boundPort: Int = -1

    @Synchronized
    private fun ensureStarted(): Int {
        val current = serverSocket
        if (current != null && !current.isClosed && boundPort > 0) {
            return boundPort
        }
        val socket = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
        serverSocket = socket
        boundPort = socket.localPort

        executor.execute {
            while (!socket.isClosed) {
                try {
                    val client = socket.accept()
                    executor.execute { handleClient(client) }
                } catch (_: IOException) {
                    if (socket.isClosed) break
                }
            }
        }
        return boundPort
    }

    fun registerStream(server: ServerConnection, item: RemoteFileItem, mimeType: String): String {
        val port = ensureStarted()
        val token = generateToken(secureRandom)
        trimSessionsIfNeeded()
        sessions[token] = StreamSession(
            token = token,
            server = server,
            item = item,
            mimeType = mimeType.ifBlank { guessMimeType(item.name) }
        )
        val encodedName = URLEncoder.encode(item.name, "UTF-8").replace("+", "%20")
        return "http://127.0.0.1:$port/$token/$encodedName"
    }

    private fun trimSessionsIfNeeded() {
        if (sessions.size < MAX_SESSIONS) return
        val oldest = sessions.entries.sortedBy { it.value.createdAt }.take(sessions.size - MAX_SESSIONS + 1)
        oldest.forEach { sessions.remove(it.key) }
    }

    private fun handleClient(client: Socket) {
        client.use { socket ->
            try {
                socket.soTimeout = 30_000
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.ISO_8859_1))
                val requestLine = reader.readLine() ?: return
                val parts = requestLine.split(' ')
                if (parts.size < 2) {
                    sendSimpleResponse(socket.getOutputStream(), "400 Bad Request", "Bad Request")
                    return
                }
                val method = parts[0].uppercase(Locale.ROOT)
                val rawTarget = parts[1]

                var rangeHeader: String? = null
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("range:", ignoreCase = true)) {
                        rangeHeader = line.substringAfter(':').trim()
                    }
                }

                if (method != "GET" && method != "HEAD") {
                    sendSimpleResponse(socket.getOutputStream(), "405 Method Not Allowed", "Method Not Allowed")
                    return
                }

                val token = extractTokenFromPath(rawTarget)
                val session = token?.let { sessions[it] }
                if (session == null) {
                    sendSimpleResponse(socket.getOutputStream(), "404 Not Found", "Stream session not found")
                    return
                }

                val totalSize = session.item.size
                val out = BufferedOutputStream(socket.getOutputStream(), 64 * 1024)

                if (totalSize > 0L) {
                    val byteRange = resolveByteRange(rangeHeader, totalSize)
                    if (byteRange == null) {
                        val header = buildString {
                            append("HTTP/1.1 416 Range Not Satisfiable\r\n")
                            append("Content-Range: bytes */$totalSize\r\n")
                            append("Content-Length: 0\r\n")
                            append("Connection: close\r\n\r\n")
                        }
                        out.write(header.toByteArray(Charsets.ISO_8859_1))
                        out.flush()
                        return
                    }

                    val statusLine = if (byteRange.isPartial) {
                        "HTTP/1.1 206 Partial Content\r\n"
                    } else {
                        "HTTP/1.1 200 OK\r\n"
                    }
                    val headers = buildString {
                        append(statusLine)
                        append("Content-Type: ${session.mimeType}\r\n")
                        append("Accept-Ranges: bytes\r\n")
                        append("Content-Length: ${byteRange.contentLength}\r\n")
                        if (byteRange.isPartial) {
                            append("Content-Range: bytes ${byteRange.start}-${byteRange.endInclusive}/$totalSize\r\n")
                        }
                        append("Cache-Control: no-store\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    out.write(headers.toByteArray(Charsets.ISO_8859_1))
                    out.flush()

                    if (method == "GET") {
                        streamBytes(session, byteRange.start, byteRange.contentLength, out)
                        out.flush()
                    }
                } else {
                    val headers = buildString {
                        append("HTTP/1.1 200 OK\r\n")
                        append("Content-Type: ${session.mimeType}\r\n")
                        append("Accept-Ranges: none\r\n")
                        append("Cache-Control: no-store\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    out.write(headers.toByteArray(Charsets.ISO_8859_1))
                    out.flush()

                    if (method == "GET") {
                        streamBytes(session, 0L, -1L, out)
                        out.flush()
                    }
                }
            } catch (_: IOException) {
                // Client cancelled or sought to a new range — expected during media streaming.
            } catch (_: Exception) {
                // Ignore broken stream sockets.
            }
        }
    }

    private fun streamBytes(session: StreamSession, startOffset: Long, length: Long, output: OutputStream) {
        when (session.server.protocol) {
            NetworkProtocol.SMB -> smbManager.streamRange(session.server, session.item.path, startOffset, length, output)
            NetworkProtocol.SFTP -> sftpManager.streamRange(session.server, session.item.path, startOffset, length, output)
            NetworkProtocol.FTP -> ftpManager.streamRange(session.server, session.item.path, startOffset, length, output)
            NetworkProtocol.WEBDAV -> webDavManager.streamRange(session.server, session.item.path, startOffset, length, output)
        }
    }

    private fun sendSimpleResponse(output: OutputStream, status: String, body: String) {
        val bodyBytes = body.toByteArray(Charsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 $status\r\n")
            append("Content-Type: text/plain; charset=utf-8\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(headers.toByteArray(Charsets.ISO_8859_1))
        output.write(bodyBytes)
        output.flush()
    }

    companion object {
        private const val MAX_SESSIONS = 16

        internal fun generateToken(random: SecureRandom = SecureRandom()): String {
            val bytes = ByteArray(16)
            random.nextBytes(bytes)
            return bytes.joinToString("") { "%02x".format(it) }
        }

        internal fun extractTokenFromPath(rawTarget: String): String? {
            val pathOnly = rawTarget.substringBefore('?').trimStart('/')
            val token = pathOnly.substringBefore('/').trim()
            return if (token.length == 32 && token.all { it in '0'..'9' || it in 'a'..'f' }) token else null
        }

        /**
         * Parses an HTTP Range header against a known total file length.
         * Returns null when the requested range is invalid / unsatisfiable (HTTP 416).
         */
        internal fun resolveByteRange(rangeHeader: String?, totalLength: Long): ByteRangeResult? {
            if (totalLength <= 0L) return null
            if (rangeHeader.isNullOrBlank() || !rangeHeader.startsWith("bytes=", ignoreCase = true)) {
                return ByteRangeResult(start = 0L, endInclusive = totalLength - 1L, isPartial = false)
            }
            val spec = rangeHeader.substringAfter('=').substringBefore(',').trim()
            val dashIdx = spec.indexOf('-')
            if (dashIdx < 0) return null

            val startStr = spec.substring(0, dashIdx).trim()
            val endStr = spec.substring(dashIdx + 1).trim()

            return if (startStr.isEmpty()) {
                // Suffix range: bytes=-500
                val suffix = endStr.toLongOrNull() ?: return null
                if (suffix <= 0L) return null
                val start = (totalLength - suffix).coerceAtLeast(0L)
                ByteRangeResult(start = start, endInclusive = totalLength - 1L, isPartial = true)
            } else {
                val start = startStr.toLongOrNull() ?: return null
                if (start < 0L || start >= totalLength) return null
                val end = if (endStr.isEmpty()) {
                    totalLength - 1L
                } else {
                    val parsedEnd = endStr.toLongOrNull() ?: return null
                    if (parsedEnd < start) return null
                    parsedEnd.coerceAtMost(totalLength - 1L)
                }
                ByteRangeResult(start = start, endInclusive = end, isPartial = true)
            }
        }

        fun guessMimeType(name: String): String {
            return when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
                "mp4", "m4v" -> "video/mp4"
                "mkv" -> "video/x-matroska"
                "webm" -> "video/webm"
                "avi" -> "video/x-msvideo"
                "mov" -> "video/quicktime"
                "3gp" -> "video/3gpp"
                "ts" -> "video/mp2t"
                "mp3" -> "audio/mpeg"
                "flac" -> "audio/flac"
                "wav" -> "audio/wav"
                "aac" -> "audio/aac"
                "ogg", "oga" -> "audio/ogg"
                "m4a" -> "audio/mp4"
                "opus" -> "audio/opus"
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                "webp" -> "image/webp"
                "gif" -> "image/gif"
                "bmp" -> "image/bmp"
                "heic", "heif" -> "image/heif"
                "avif" -> "image/avif"
                "txt", "log", "md" -> "text/plain; charset=utf-8"
                "json" -> "application/json"
                "xml" -> "text/xml"
                "html", "htm" -> "text/html"
                "pdf" -> "application/pdf"
                else -> "application/octet-stream"
            }
        }
    }
}
