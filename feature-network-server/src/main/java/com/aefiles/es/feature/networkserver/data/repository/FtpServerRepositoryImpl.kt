package com.aefiles.es.feature.networkserver.data.repository

import android.content.Context
import android.content.Intent
import com.aefiles.es.feature.networkserver.data.server.FtpServerManager
import com.aefiles.es.feature.networkserver.data.server.FtpServerService
import com.aefiles.es.feature.networkserver.data.util.NetworkUtils
import com.aefiles.es.feature.networkserver.domain.model.FtpServerConfig
import com.aefiles.es.feature.networkserver.domain.model.FtpServerState
import com.aefiles.es.feature.networkserver.domain.repository.FtpServerRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FtpServerRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val serverManager: FtpServerManager
) : FtpServerRepository {

    override fun getServerState(): StateFlow<FtpServerState> = serverManager.serverState

    override suspend fun startServer(config: FtpServerConfig): Result<Unit> {
        val result = serverManager.startServer(config)
        if (result.isSuccess) {
            try {
                val serviceIntent = Intent(context, FtpServerService::class.java).apply {
                    action = FtpServerService.ACTION_START
                }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return result
    }

    override suspend fun stopServer(): Result<Unit> {
        try {
            val serviceIntent = Intent(context, FtpServerService::class.java).apply {
                action = FtpServerService.ACTION_STOP
            }
            context.startService(serviceIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return serverManager.stopServer()
    }

    override fun getLanIpAddress(): String? = NetworkUtils.getLocalIpAddress()

    override fun getAllLanIps(): List<String> = NetworkUtils.getAllLanIps()

    override fun clearEventHistory() = serverManager.clearHistory()
}
