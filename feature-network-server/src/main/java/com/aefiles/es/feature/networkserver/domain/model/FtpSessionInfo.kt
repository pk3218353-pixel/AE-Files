package com.aefiles.es.feature.networkserver.domain.model

data class FtpSessionInfo(
    val id: String,
    val clientIp: String,
    val username: String,
    val connectedAt: Long = System.currentTimeMillis(),
    val lastActivityAt: Long = System.currentTimeMillis(),
    val activeCommand: String? = null
)
