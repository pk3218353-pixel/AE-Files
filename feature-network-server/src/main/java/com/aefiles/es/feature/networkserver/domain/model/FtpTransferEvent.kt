package com.aefiles.es.feature.networkserver.domain.model

import java.util.UUID

enum class FtpEventType(val label: String) {
    CONNECT("CONNECT"),
    DISCONNECT("DISCONNECT"),
    LOGIN("LOGIN"),
    DOWNLOAD("DOWNLOAD"),
    UPLOAD("UPLOAD"),
    DELETE("DELETE"),
    MKDIR("MKDIR"),
    COMMAND("COMMAND")
}

data class FtpTransferEvent(
    val id: String = UUID.randomUUID().toString(),
    val type: FtpEventType,
    val clientIp: String,
    val username: String,
    val filePath: String? = null,
    val detail: String,
    val timestamp: Long = System.currentTimeMillis()
)
