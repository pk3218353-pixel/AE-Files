package com.aefiles.es.feature.networkserver.data.server

import android.os.Environment
import com.aefiles.es.feature.networkserver.data.util.NetworkUtils
import com.aefiles.es.feature.networkserver.domain.model.FtpEventType
import com.aefiles.es.feature.networkserver.domain.model.FtpServerConfig
import com.aefiles.es.feature.networkserver.domain.model.FtpServerState
import com.aefiles.es.feature.networkserver.domain.model.FtpSessionInfo
import com.aefiles.es.feature.networkserver.domain.model.FtpTransferEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.apache.ftpserver.FtpServer
import org.apache.ftpserver.FtpServerFactory
import org.apache.ftpserver.ftplet.DefaultFtplet
import org.apache.ftpserver.ftplet.FtpException
import org.apache.ftpserver.ftplet.FtpReply
import org.apache.ftpserver.ftplet.FtpRequest
import org.apache.ftpserver.ftplet.FtpSession
import org.apache.ftpserver.ftplet.Ftplet
import org.apache.ftpserver.ftplet.FtpletResult
import org.apache.ftpserver.listener.ListenerFactory
import org.apache.ftpserver.usermanager.impl.BaseUser
import org.apache.ftpserver.usermanager.impl.WritePermission
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FtpServerManager @Inject constructor() {

    private val _serverState = MutableStateFlow(
        FtpServerState(
            rootPath = Environment.getExternalStorageDirectory().absolutePath,
            serverIp = NetworkUtils.getLocalIpAddress()
        )
    )
    val serverState: StateFlow<FtpServerState> = _serverState.asStateFlow()

    private var serverInstance: FtpServer? = null

    suspend fun startServer(config: FtpServerConfig): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (serverInstance != null && !(serverInstance?.isStopped ?: true)) {
                return@withContext Result.success(Unit)
            }

            if (!config.anonymousAccess && config.password.isBlank()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Password is required when anonymous access is disabled")
                )
            }

            val lanIp = NetworkUtils.getLocalIpAddress() ?: "127.0.0.1"
            val rootDir = File(config.rootFolderPath)
            if (!rootDir.exists()) rootDir.mkdirs()

            val serverFactory = FtpServerFactory()
            val listenerFactory = ListenerFactory().apply {
                port = config.port
                serverAddress = "0.0.0.0"
            }
            serverFactory.addListener("default", listenerFactory.createListener())

            val userManager = serverFactory.userManager
            val user = BaseUser().apply {
                name = if (config.anonymousAccess) "anonymous" else config.username
                if (!config.anonymousAccess && config.password.isNotBlank()) {
                    password = config.password
                }
                homeDirectory = rootDir.absolutePath
                if (config.allowWrite) {
                    authorities = listOf(WritePermission())
                }
                setEnabled(true)
            }
            userManager.save(user)

            val ftplets = mutableMapOf<String, Ftplet>()
            ftplets["activityMonitor"] = object : DefaultFtplet() {
                override fun onConnect(session: FtpSession): FtpletResult {
                    val clientIp = session.clientAddress?.address?.hostAddress ?: "Unknown"
                    val sessionInfo = FtpSessionInfo(
                        id = session.sessionId.toString(),
                        clientIp = clientIp,
                        username = session.user?.name ?: "Pending"
                    )
                    _serverState.update { state ->
                        state.copy(
                            activeSessions = state.activeSessions + sessionInfo,
                            recentEvents = listOf(
                                FtpTransferEvent(
                                    type = FtpEventType.CONNECT,
                                    clientIp = clientIp,
                                    username = sessionInfo.username,
                                    detail = "Client connected from $clientIp"
                                )
                            ) + state.recentEvents.take(49)
                        )
                    }
                    return FtpletResult.DEFAULT
                }

                override fun onDisconnect(session: FtpSession): FtpletResult {
                    val clientIp = session.clientAddress?.address?.hostAddress ?: "Unknown"
                    val id = session.sessionId.toString()
                    _serverState.update { state ->
                        state.copy(
                            activeSessions = state.activeSessions.filter { it.id != id },
                            recentEvents = listOf(
                                FtpTransferEvent(
                                    type = FtpEventType.DISCONNECT,
                                    clientIp = clientIp,
                                    username = session.user?.name ?: "anonymous",
                                    detail = "Client disconnected"
                                )
                            ) + state.recentEvents.take(49)
                        )
                    }
                    return FtpletResult.DEFAULT
                }

                override fun onLogin(session: FtpSession, request: FtpRequest): FtpletResult {
                    val clientIp = session.clientAddress?.address?.hostAddress ?: "Unknown"
                    val username = session.user?.name ?: "anonymous"
                    val id = session.sessionId.toString()
                    _serverState.update { state ->
                        state.copy(
                            activeSessions = state.activeSessions.map {
                                if (it.id == id) it.copy(username = username) else it
                            },
                            recentEvents = listOf(
                                FtpTransferEvent(
                                    type = FtpEventType.LOGIN,
                                    clientIp = clientIp,
                                    username = username,
                                    detail = "User '$username' authenticated"
                                )
                            ) + state.recentEvents.take(49)
                        )
                    }
                    return FtpletResult.DEFAULT
                }

                override fun onDownloadEnd(session: FtpSession, request: FtpRequest): FtpletResult {
                    val clientIp = session.clientAddress?.address?.hostAddress ?: "Unknown"
                    val username = session.user?.name ?: "anonymous"
                    val path = request.argument ?: ""
                    _serverState.update { state ->
                        state.copy(
                            totalDownloads = state.totalDownloads + 1,
                            recentEvents = listOf(
                                FtpTransferEvent(
                                    type = FtpEventType.DOWNLOAD,
                                    clientIp = clientIp,
                                    username = username,
                                    filePath = path,
                                    detail = "Downloaded: $path"
                                )
                            ) + state.recentEvents.take(49)
                        )
                    }
                    return FtpletResult.DEFAULT
                }

                override fun onUploadEnd(session: FtpSession, request: FtpRequest): FtpletResult {
                    val clientIp = session.clientAddress?.address?.hostAddress ?: "Unknown"
                    val username = session.user?.name ?: "anonymous"
                    val path = request.argument ?: ""
                    _serverState.update { state ->
                        state.copy(
                            totalUploads = state.totalUploads + 1,
                            recentEvents = listOf(
                                FtpTransferEvent(
                                    type = FtpEventType.UPLOAD,
                                    clientIp = clientIp,
                                    username = username,
                                    filePath = path,
                                    detail = "Uploaded: $path"
                                )
                            ) + state.recentEvents.take(49)
                        )
                    }
                    return FtpletResult.DEFAULT
                }

                override fun onDeleteEnd(session: FtpSession, request: FtpRequest): FtpletResult {
                    val clientIp = session.clientAddress?.address?.hostAddress ?: "Unknown"
                    val username = session.user?.name ?: "anonymous"
                    val path = request.argument ?: ""
                    _serverState.update { state ->
                        state.copy(
                            recentEvents = listOf(
                                FtpTransferEvent(
                                    type = FtpEventType.DELETE,
                                    clientIp = clientIp,
                                    username = username,
                                    filePath = path,
                                    detail = "Deleted: $path"
                                )
                            ) + state.recentEvents.take(49)
                        )
                    }
                    return FtpletResult.DEFAULT
                }

                override fun onMkdirEnd(session: FtpSession, request: FtpRequest): FtpletResult {
                    val clientIp = session.clientAddress?.address?.hostAddress ?: "Unknown"
                    val username = session.user?.name ?: "anonymous"
                    val path = request.argument ?: ""
                    _serverState.update { state ->
                        state.copy(
                            recentEvents = listOf(
                                FtpTransferEvent(
                                    type = FtpEventType.MKDIR,
                                    clientIp = clientIp,
                                    username = username,
                                    filePath = path,
                                    detail = "Created directory: $path"
                                )
                            ) + state.recentEvents.take(49)
                        )
                    }
                    return FtpletResult.DEFAULT
                }

                override fun afterCommand(session: FtpSession, request: FtpRequest, reply: FtpReply): FtpletResult {
                    val id = session.sessionId.toString()
                    val cmd = request.command ?: ""
                    _serverState.update { state ->
                        state.copy(
                            activeSessions = state.activeSessions.map {
                                if (it.id == id) it.copy(lastActivityAt = System.currentTimeMillis(), activeCommand = cmd) else it
                            }
                        )
                    }
                    return FtpletResult.DEFAULT
                }
            }
            serverFactory.ftplets = ftplets

            val created = serverFactory.createServer()
            created.start()
            serverInstance = created

            val ftpUrl = "ftp://$lanIp:${config.port}"

            _serverState.update {
                it.copy(
                    isStarted = true,
                    serverIp = lanIp,
                    serverPort = config.port,
                    rootPath = config.rootFolderPath,
                    rootDisplayName = config.rootFolderDisplayName,
                    anonymousAccess = config.anonymousAccess,
                    username = config.username,
                    password = config.password,
                    allowWrite = config.allowWrite,
                    ftpUrl = ftpUrl,
                    startedAt = System.currentTimeMillis(),
                    errorMessage = null
                )
            }

            Result.success(Unit)
        } catch (e: Exception) {
            _serverState.update { it.copy(isStarted = false, errorMessage = e.message) }
            Result.failure(e)
        }
    }

    suspend fun stopServer(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            serverInstance?.stop()
            serverInstance = null
            _serverState.update {
                it.copy(
                    isStarted = false,
                    activeSessions = emptyList(),
                    errorMessage = null
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun clearHistory() {
        _serverState.update { it.copy(recentEvents = emptyList()) }
    }
}
