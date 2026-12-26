package com.aefiles.es.feature.networkserver.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aefiles.es.feature.networkserver.data.util.QrCodeGenerator
import com.aefiles.es.feature.networkserver.domain.model.FtpServerConfig
import com.aefiles.es.feature.networkserver.domain.repository.FtpServerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class FtpServerViewModel @Inject constructor(
    private val repository: FtpServerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FtpServerUiState())
    val uiState: StateFlow<FtpServerUiState> = _uiState.asStateFlow()

    init {
        observeServerState()
        refreshIps()
        startUptimeTicker()
    }

    private fun observeServerState() {
        viewModelScope.launch {
            repository.getServerState().collect { state ->
                val qr = if (state.isStarted && !state.ftpUrl.isNullOrBlank()) {
                    withContext(Dispatchers.Default) {
                        QrCodeGenerator.generateQrBitmap(state.ftpUrl)
                    }
                } else null

                _uiState.update {
                    it.copy(
                        serverState = state,
                        qrBitmap = qr
                    )
                }
            }
        }
    }

    private fun refreshIps() {
        val ips = repository.getAllLanIps()
        _uiState.update { it.copy(availableIps = ips) }
    }

    private fun startUptimeTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(1000)
                if (_uiState.value.isRunning) {
                    // Trigger recomposition for uptime ticker
                    _uiState.update { it.copy() }
                }
            }
        }
    }

    fun toggleServer() {
        if (_uiState.value.isRunning) {
            stopServer()
        } else {
            startServer()
        }
    }

    fun startServer() {
        viewModelScope.launch {
            _uiState.update { it.copy(isStarting = true) }
            val res = repository.startServer(_uiState.value.config)
            _uiState.update {
                it.copy(
                    isStarting = false,
                    userMessage = if (res.isSuccess) "FTP Server started on port ${it.config.port}"
                    else "Failed to start server: ${res.exceptionOrNull()?.message}"
                )
            }
        }
    }

    fun stopServer() {
        viewModelScope.launch {
            val res = repository.stopServer()
            _uiState.update {
                it.copy(
                    userMessage = if (res.isSuccess) "FTP Server stopped"
                    else "Error stopping server: ${res.exceptionOrNull()?.message}"
                )
            }
        }
    }

    fun updateConfig(update: (FtpServerConfig) -> FtpServerConfig) {
        if (_uiState.value.isRunning) {
            _uiState.update { it.copy(userMessage = "Stop server first to modify configuration") }
            return
        }
        _uiState.update { it.copy(config = update(it.config)) }
    }

    fun setRootFolder(path: String, displayName: String) {
        updateConfig {
            it.copy(rootFolderPath = path, rootFolderDisplayName = displayName)
        }
        _uiState.update { it.copy(userMessage = "Shared folder set to '$displayName'") }
    }

    fun setPort(port: Int) {
        val validPort = port.coerceIn(1024, 65535)
        updateConfig { it.copy(port = validPort) }
    }

    fun setAnonymous(enabled: Boolean) {
        updateConfig { it.copy(anonymousAccess = enabled) }
    }

    fun setCredentials(user: String, pass: String) {
        updateConfig { it.copy(username = user, password = pass) }
    }

    fun setAllowWrite(allow: Boolean) {
        updateConfig { it.copy(allowWrite = allow) }
    }

    fun clearEvents() {
        repository.clearEventHistory()
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }
}
