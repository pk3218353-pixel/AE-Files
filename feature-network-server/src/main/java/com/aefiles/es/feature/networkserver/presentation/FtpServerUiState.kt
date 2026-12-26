package com.aefiles.es.feature.networkserver.presentation

import androidx.compose.ui.graphics.ImageBitmap
import com.aefiles.es.feature.networkserver.domain.model.FtpServerConfig
import com.aefiles.es.feature.networkserver.domain.model.FtpServerState

data class FtpServerUiState(
    val serverState: FtpServerState = FtpServerState(),
    val config: FtpServerConfig = FtpServerConfig(),
    val qrBitmap: ImageBitmap? = null,
    val isStarting: Boolean = false,
    val userMessage: String? = null,
    val isConfigDialogOpen: Boolean = false,
    val availableIps: List<String> = emptyList()
) {
    val isRunning: Boolean
        get() = serverState.isStarted

    val formattedUptime: String
        get() {
            if (!isRunning || serverState.startedAt <= 0L) return "00:00"
            val diffSec = (System.currentTimeMillis() - serverState.startedAt) / 1000
            val hours = diffSec / 3600
            val mins = (diffSec % 3600) / 60
            val secs = diffSec % 60
            return if (hours > 0) String.format("%02d:%02d:%02d", hours, mins, secs)
            else String.format("%02d:%02d", mins, secs)
        }
}
