package com.aefiles.es.feature.networkserver.domain.model

data class FtpServerState(
    val isStarted: Boolean = false,
    val serverIp: String? = null,
    val serverPort: Int = 2121,
    val rootPath: String = "",
    val rootDisplayName: String = "Internal Storage",
    val anonymousAccess: Boolean = true,
    val username: String = "aefiles",
    val password: String = "",
    val allowWrite: Boolean = true,
    val ftpUrl: String? = null,
    val activeSessions: List<FtpSessionInfo> = emptyList(),
    val recentEvents: List<FtpTransferEvent> = emptyList(),
    val totalDownloads: Int = 0,
    val totalUploads: Int = 0,
    val startedAt: Long = 0L,
    val errorMessage: String? = null
) {
    val activeClientsCount: Int
        get() = activeSessions.size
}
