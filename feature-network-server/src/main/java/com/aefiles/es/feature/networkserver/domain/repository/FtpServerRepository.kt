package com.aefiles.es.feature.networkserver.domain.repository

import com.aefiles.es.feature.networkserver.domain.model.FtpServerConfig
import com.aefiles.es.feature.networkserver.domain.model.FtpServerState
import kotlinx.coroutines.flow.StateFlow

interface FtpServerRepository {
    fun getServerState(): StateFlow<FtpServerState>
    suspend fun startServer(config: FtpServerConfig): Result<Unit>
    suspend fun stopServer(): Result<Unit>
    fun getLanIpAddress(): String?
    fun getAllLanIps(): List<String>
    fun clearEventHistory()
}
