package com.aefiles.es.feature.networkclient.domain.model

import java.util.UUID

data class ServerConnection(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val protocol: NetworkProtocol,
    val host: String,
    val port: Int = protocol.defaultPort,
    val username: String = "",
    val password: String = "",
    val anonymous: Boolean = false,
    val shareName: String = "",
    val basePath: String = "/",
    val isSecured: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastConnectedAt: Long = 0L
) {
    val displayAddress: String
        get() = when (protocol) {
            NetworkProtocol.SMB -> if (shareName.isNotBlank()) "smb://$host:$port/$shareName" else "smb://$host:$port"
            NetworkProtocol.FTP -> "ftp://$host:$port"
            NetworkProtocol.WEBDAV -> {
                val scheme = if (isSecured) "https" else "http"
                val path = if (basePath.startsWith("/")) basePath else "/$basePath"
                "$scheme://$host:$port$path"
            }
            NetworkProtocol.SFTP -> {
                val path = if (basePath.isBlank() || basePath == "/") "" else if (basePath.startsWith("/")) basePath else "/$basePath"
                "sftp://$host:$port$path"
            }
        }

    val displayUrl: String
        get() = displayAddress
}
