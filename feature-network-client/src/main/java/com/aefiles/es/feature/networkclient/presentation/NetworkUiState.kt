package com.aefiles.es.feature.networkclient.presentation

import com.aefiles.es.core.data.clipboard.UniversalClipboardState
import com.aefiles.es.feature.networkclient.domain.model.DiscoveredServer
import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import com.aefiles.es.feature.networkclient.domain.model.TransferStatus
import com.aefiles.es.feature.networkclient.domain.model.TransferTask

data class NetworkUiState(
    val connections: List<ServerConnection> = emptyList(),
    val discoveredServers: List<DiscoveredServer> = emptyList(),
    val isScanningLan: Boolean = false,
    val scanProgress: Float = 0f,
    val scanStatusMessage: String = "",
    val activeServer: ServerConnection? = null,
    val remoteFiles: List<RemoteFileItem> = emptyList(),
    val currentRemotePath: String = "/",
    val pathSegments: List<Pair<String, String>> = listOf("Root" to "/"),
    val isLoading: Boolean = false,
    val isConnecting: Boolean = false,
    val isTestingConnection: Boolean = false,
    val testResult: Pair<Boolean, String>? = null,
    val errorMessage: String? = null,
    val userMessage: String? = null,
    val isAddDialogOpen: Boolean = false,
    val editingConnection: ServerConnection? = null,
    val isTransferSheetOpen: Boolean = false,
    val transfers: List<TransferTask> = emptyList(),
    val isCreateFolderDialogOpen: Boolean = false,
    val itemToDelete: RemoteFileItem? = null,
    val itemToInspect: RemoteFileItem? = null,
    val selectedFilterCategory: String = "ALL",
    val isGridView: Boolean = false,
    val thumbnailPaths: Map<String, String> = emptyMap(),
    val universalClipboard: UniversalClipboardState? = null
) {
    val activeTransfersCount: Int
        get() = transfers.count { it.status == TransferStatus.RUNNING || it.status == TransferStatus.QUEUED }

    val completedTransfersCount: Int
        get() = transfers.count { it.status == TransferStatus.COMPLETED }

    val directories: List<RemoteFileItem>
        get() = remoteFiles.filter { it.isDirectory }.sortedBy { it.name.lowercase() }

    val files: List<RemoteFileItem>
        get() = remoteFiles.filter { !it.isDirectory }.sortedBy { it.name.lowercase() }

    val totalPayloadBytes: Long
        get() = files.sumOf { it.size }
}
