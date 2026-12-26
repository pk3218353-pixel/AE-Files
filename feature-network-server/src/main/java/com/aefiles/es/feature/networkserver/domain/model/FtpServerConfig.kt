package com.aefiles.es.feature.networkserver.domain.model

import android.os.Environment

data class FtpServerConfig(
    val port: Int = 2121,
    val rootFolderPath: String = Environment.getExternalStorageDirectory().absolutePath,
    val rootFolderDisplayName: String = "Internal Storage",
    val anonymousAccess: Boolean = false,
    val username: String = "aefiles",
    val password: String = "",
    val allowWrite: Boolean = false
)
