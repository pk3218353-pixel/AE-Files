package com.aefiles.es.feature.networkclient.presentation

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aefiles.es.feature.networkclient.data.cache.RemoteThumbnailManager
import com.aefiles.es.feature.networkclient.data.discovery.LanDeviceScanner
import com.aefiles.es.feature.networkclient.data.discovery.ScanProgress
import com.aefiles.es.feature.networkclient.data.stream.RemoteStreamServer
import com.aefiles.es.feature.networkclient.domain.model.DiscoveredServer
import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import com.aefiles.es.feature.networkclient.domain.repository.NetworkRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class NetworkViewModel @Inject constructor(
    private val repository: NetworkRepository,
    private val lanScanner: LanDeviceScanner,
    private val thumbnailManager: RemoteThumbnailManager,
    private val streamServer: RemoteStreamServer
) : ViewModel() {

    private val _uiState = MutableStateFlow(NetworkUiState())
    val uiState: StateFlow<NetworkUiState> = _uiState.asStateFlow()

    init {
        loadSavedConnections()
        observeTransferQueue()
    }

    private fun loadSavedConnections() {
        viewModelScope.launch {
            repository.getSavedConnections().collect { connections ->
                _uiState.update { it.copy(connections = connections) }
            }
        }
    }

    private fun observeTransferQueue() {
        viewModelScope.launch {
            repository.getTransfers().collect { transfers ->
                _uiState.update {
                    it.copy(transfers = transfers)
                }
            }
        }
    }

    fun startLanScan() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanningLan = true,
                    scanProgress = 0f,
                    scanStatusMessage = "Starting LAN scan...",
                    discoveredServers = emptyList()
                )
            }

            lanScanner.scanNetwork().collect { progress ->
                when (progress) {
                    is ScanProgress.Scanning -> {
                        _uiState.update {
                            it.copy(
                                scanProgress = progress.progress,
                                scanStatusMessage = progress.statusMessage,
                                discoveredServers = progress.foundSoFar
                            )
                        }
                    }
                    is ScanProgress.Completed -> {
                        _uiState.update {
                            it.copy(
                                isScanningLan = false,
                                scanProgress = 1f,
                                scanStatusMessage = progress.message,
                                discoveredServers = progress.devices
                            )
                        }
                    }
                }
            }
        }
    }

    fun connectToDiscoveredServer(discovered: DiscoveredServer) {
        val conn = ServerConnection(
            id = UUID.randomUUID().toString(),
            name = discovered.name,
            host = discovered.host,
            port = discovered.port,
            protocol = discovered.protocol,
            shareName = "",
            anonymous = true
        )
        connectToServer(conn)
    }

    fun openAddConnectionForDiscovered(discovered: DiscoveredServer) {
        val prefilled = ServerConnection(
            id = UUID.randomUUID().toString(),
            name = discovered.name,
            host = discovered.host,
            port = discovered.port,
            protocol = discovered.protocol,
            shareName = "",
            anonymous = true
        )
        openAddConnectionDialog(prefilled)
    }

    fun openAddConnectionDialog(connection: ServerConnection? = null) {
        _uiState.update {
            it.copy(
                isAddDialogOpen = true,
                editingConnection = connection,
                testResult = null
            )
        }
    }

    fun closeAddConnectionDialog() {
        _uiState.update {
            it.copy(
                isAddDialogOpen = false,
                editingConnection = null,
                testResult = null
            )
        }
    }

    fun testConnection(connection: ServerConnection) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConnection = true, testResult = null) }
            val res = repository.testConnection(connection)
            _uiState.update {
                it.copy(
                    isTestingConnection = false,
                    testResult = if (res.isSuccess) {
                        true to "Connection verified successfully!"
                    } else {
                        false to (res.exceptionOrNull()?.message ?: "Connection test failed")
                    }
                )
            }
        }
    }

    fun saveConnection(connection: ServerConnection) {
        viewModelScope.launch {
            repository.saveConnection(connection)
            closeAddConnectionDialog()
            _uiState.update { it.copy(userMessage = "Saved '" + connection.name + "'") }
        }
    }

    fun deleteConnection(connection: ServerConnection) {
        viewModelScope.launch {
            repository.deleteConnection(connection.id)
            if (_uiState.value.activeServer?.id == connection.id) {
                disconnect()
            }
            _uiState.update { it.copy(userMessage = "Deleted '" + connection.name + "'") }
        }
    }

    fun connectToServer(server: ServerConnection) {
        _uiState.update {
            it.copy(
                activeServer = server,
                currentRemotePath = "/",
                pathSegments = listOf("Root" to "/"),
                isLoading = true,
                errorMessage = null
            )
        }
        loadRemoteDirectory(server, "/")
    }

    fun disconnect() {
        _uiState.update {
            it.copy(
                activeServer = null,
                remoteFiles = emptyList(),
                thumbnailPaths = emptyMap(),
                currentRemotePath = "/",
                pathSegments = listOf("Root" to "/")
            )
        }
    }

    fun toggleViewMode() {
        _uiState.update { it.copy(isGridView = !it.isGridView) }
    }

    fun requestThumbnail(item: RemoteFileItem) {
        val server = _uiState.value.activeServer ?: return
        if (_uiState.value.thumbnailPaths.containsKey(item.id)) return

        thumbnailManager.getCachedThumbnail(server, item)?.let { cached ->
            _uiState.update { state ->
                state.copy(thumbnailPaths = state.thumbnailPaths + (item.id to cached.absolutePath))
            }
            return
        }

        viewModelScope.launch {
            val fetched = thumbnailManager.getOrFetchThumbnail(server, item) ?: return@launch
            // Guard against stale responses after switching servers.
            if (_uiState.value.activeServer?.id != server.id) return@launch
            _uiState.update { state ->
                state.copy(thumbnailPaths = state.thumbnailPaths + (item.id to fetched.absolutePath))
            }
        }
    }

    fun loadRemoteDirectory(path: String) {
        val server = _uiState.value.activeServer ?: return
        loadRemoteDirectory(server, path)
    }

    fun loadRemoteDirectory(server: ServerConnection, path: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, currentRemotePath = path) }

            val res = repository.listRemoteFiles(server, path)
            if (res.isSuccess) {
                val files = res.getOrDefault(emptyList())
                val segments = buildPathSegments(path)
                val cachedThumbs = buildMap {
                    for (file in files) {
                        val cached = thumbnailManager.getCachedThumbnail(server, file)
                        if (cached != null) put(file.id, cached.absolutePath)
                    }
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        remoteFiles = files,
                        pathSegments = segments,
                        thumbnailPaths = cachedThumbs,
                        errorMessage = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        remoteFiles = emptyList(),
                        pathSegments = buildPathSegments(path),
                        errorMessage = res.exceptionOrNull()?.message ?: "Failed to list remote folder"
                    )
                }
            }
        }
    }

    fun createStreamTarget(item: RemoteFileItem): Pair<Uri, String>? {
        val server = _uiState.value.activeServer ?: return null
        if (item.isDirectory) return null
        val mime = RemoteStreamServer.guessMimeType(item.name)
        val url = streamServer.registerStream(server, item, mime)
        return Uri.parse(url) to mime
    }

    fun onRemoteItemClick(item: RemoteFileItem) {
        val server = _uiState.value.activeServer ?: return
        if (item.isDirectory) {
            loadRemoteDirectory(server, item.path)
        } else {
            _uiState.update { it.copy(itemToInspect = item) }
        }
    }

    fun navigateUp() {
        val current = _uiState.value.currentRemotePath
        if (current == "/" || current.isBlank()) {
            disconnect()
            return
        }
        val parent = current.substringBeforeLast('/').ifBlank { "/" }
        val server = _uiState.value.activeServer ?: return
        loadRemoteDirectory(server, parent)
    }

    fun downloadRemoteItem(item: RemoteFileItem) {
        val server = _uiState.value.activeServer ?: return
        repository.downloadFile(server, item)
        _uiState.update {
            it.copy(
                userMessage = "Added '" + item.name + "' to download queue",
                isTransferSheetOpen = true
            )
        }
    }

    fun uploadLocalFile(localFile: File) {
        val server = _uiState.value.activeServer ?: return
        val currentPath = _uiState.value.currentRemotePath
        repository.uploadFile(server, localFile, currentPath)
        _uiState.update {
            it.copy(
                userMessage = "Added '" + localFile.name + "' to upload queue",
                isTransferSheetOpen = true
            )
        }
    }

    fun createRemoteFolder(name: String) {
        val server = _uiState.value.activeServer ?: return
        val currentPath = _uiState.value.currentRemotePath
        val newPath = if (currentPath.endsWith("/")) currentPath + name else currentPath + "/" + name

        viewModelScope.launch {
            val res = repository.createRemoteDirectory(server, newPath)
            if (res.isSuccess) {
                _uiState.update { it.copy(userMessage = "Created remote folder '$name'", isCreateFolderDialogOpen = false) }
                loadRemoteDirectory(server, currentPath)
            } else {
                _uiState.update { it.copy(userMessage = "Error: " + (res.exceptionOrNull()?.message ?: "")) }
            }
        }
    }

    fun deleteRemoteItem(item: RemoteFileItem) {
        val server = _uiState.value.activeServer ?: return
        val currentPath = _uiState.value.currentRemotePath

        viewModelScope.launch {
            val res = repository.deleteRemoteItem(server, item)
            _uiState.update { it.copy(itemToDelete = null) }
            if (res.isSuccess) {
                _uiState.update { it.copy(userMessage = "Deleted '" + item.name + "'") }
                loadRemoteDirectory(server, currentPath)
            } else {
                _uiState.update { it.copy(userMessage = "Delete failed: " + (res.exceptionOrNull()?.message ?: "")) }
            }
        }
    }

    fun toggleTransferSheet(open: Boolean? = null) {
        _uiState.update { it.copy(isTransferSheetOpen = open ?: !it.isTransferSheetOpen) }
    }

    fun cancelTransfer(taskId: String) = repository.cancelTransfer(taskId)
    fun clearCompletedTransfers() = repository.clearCompletedTransfers()

    fun openCreateFolderDialog() { _uiState.update { it.copy(isCreateFolderDialogOpen = true) } }
    fun closeCreateFolderDialog() { _uiState.update { it.copy(isCreateFolderDialogOpen = false) } }

    fun openDeleteConfirm(item: RemoteFileItem) { _uiState.update { it.copy(itemToDelete = item) } }
    fun closeDeleteConfirm() { _uiState.update { it.copy(itemToDelete = null) } }

    fun openInspect(item: RemoteFileItem) { _uiState.update { it.copy(itemToInspect = item) } }
    fun closeInspect() { _uiState.update { it.copy(itemToInspect = null) } }

    fun clearUserMessage() { _uiState.update { it.copy(userMessage = null) } }

    private fun buildPathSegments(path: String): List<Pair<String, String>> {
        if (path.isBlank() || path == "/") return listOf("Root" to "/")
        val parts = path.trim('/').split('/')
        val result = mutableListOf("Root" to "/")
        var current = ""
        parts.forEach { part ->
            current += "/" + part
            result.add(part to current)
        }
        return result
    }
}
