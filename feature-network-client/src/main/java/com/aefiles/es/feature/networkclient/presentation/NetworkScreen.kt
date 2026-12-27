package com.aefiles.es.feature.networkclient.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aefiles.es.core.ui.components.AeGlassCard
import com.aefiles.es.core.ui.components.AeTopAppBar
import com.aefiles.es.core.ui.components.EmptyStateView
import com.aefiles.es.core.ui.components.FileTypeClassifier
import com.aefiles.es.core.ui.components.TechBadge
import com.aefiles.es.core.ui.components.resolveFileVisualTokens
import com.aefiles.es.core.ui.theme.LocalAeGlassTokens
import com.aefiles.es.feature.networkclient.domain.model.DiscoveredServer
import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import com.aefiles.es.feature.networkclient.presentation.components.AddServerConnectionDialog
import com.aefiles.es.feature.networkclient.presentation.components.DiscoveredServerCard
import com.aefiles.es.feature.networkclient.presentation.components.RemoteGridItemCard
import com.aefiles.es.feature.networkclient.presentation.components.RemoteItemCard
import com.aefiles.es.feature.networkclient.presentation.components.ServerConnectionCard
import com.aefiles.es.feature.networkclient.presentation.components.TransferQueueBottomSheet
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NetworkTabMode(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    REMOTE_CLIENT("Remote Shares", Icons.Outlined.Hub),
    FTP_SERVER("Host FTP Server", Icons.Outlined.Dns)
}

@Composable
fun NetworkScreen(
    onDoubleBackExit: (() -> Unit)? = null,
    onOpenRemoteMedia: ((uri: android.net.Uri, name: String, mimeType: String, size: Long, lastModified: Long) -> Unit)? = null,
    viewModel: NetworkViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val isDark = LocalAeGlassTokens.current.isDark
    var selectedTabMode by remember { mutableStateOf(NetworkTabMode.REMOTE_CLIENT) }

    BackHandler(enabled = true) {
        when {
            uiState.isTransferSheetOpen -> {
                viewModel.toggleTransferSheet(false)
            }
            uiState.isAddDialogOpen -> {
                viewModel.closeAddConnectionDialog()
            }
            uiState.isCreateFolderDialogOpen -> {
                viewModel.closeCreateFolderDialog()
            }
            uiState.itemToDelete != null -> {
                viewModel.closeDeleteConfirm()
            }
            uiState.activeServer != null -> {
                viewModel.navigateUp()
            }
            else -> {
                onDoubleBackExit?.invoke()
            }
        }
    }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    Scaffold(
        topBar = {
            if (uiState.activeServer != null) {
                RemoteExplorerTopBar(
                    server = uiState.activeServer!!,
                    isGridView = uiState.isGridView,
                    onToggleViewMode = viewModel::toggleViewMode,
                    onNavigateUp = viewModel::navigateUp,
                    onRefresh = { viewModel.loadRemoteDirectory(path = uiState.currentRemotePath) },
                    onCreateFolder = viewModel::openCreateFolderDialog,
                    onOpenTransfers = { viewModel.toggleTransferSheet(true) },
                    activeTransfersCount = uiState.activeTransfersCount
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AeTopAppBar(
                        title = if (selectedTabMode == NetworkTabMode.REMOTE_CLIENT) "Network Shares" else "FTP Server Host",
                        eyebrow = if (selectedTabMode == NetworkTabMode.REMOTE_CLIENT) "REMOTE STORAGE" else "LOCAL BROADCAST",
                        onNavigateUp = null
                    )

                    // Frosted Glass Mode Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        NetworkTabMode.values().forEach { mode ->
                            val isSelected = selectedTabMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                        else Color.Transparent
                                    )
                                    .clickable { selectedTabMode = mode }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = mode.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = mode.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (uiState.activeServer == null && selectedTabMode == NetworkTabMode.REMOTE_CLIENT) {
                FloatingActionButton(
                    onClick = { viewModel.openAddConnectionDialog() },
                    shape = CircleShape,
                    containerColor = if (isDark) Color(0xFF0284C7) else Color(0xFF0284C7),
                    contentColor = Color.White,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 92.dp, end = 4.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Server Connection")
                }
            }
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 90.dp)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            if (uiState.activeServer != null) {
                val streamIfSupported: (RemoteFileItem) -> Unit = { item ->
                    val ext = FileTypeClassifier.normalizedExtension(item.extension, item.name)
                    val isStreamable = !item.isDirectory && (
                        FileTypeClassifier.isVideo(item.extension, item.name) ||
                        FileTypeClassifier.isAudio(item.extension, item.name) ||
                        FileTypeClassifier.isImage(item.extension, item.name) ||
                        ext in FileTypeClassifier.CODE_EXTENSIONS ||
                        ext in setOf("txt", "log", "md", "csv")
                    )
                    if (isStreamable && onOpenRemoteMedia != null) {
                        val target = viewModel.createStreamTarget(item)
                        if (target != null) {
                            onOpenRemoteMedia(target.first, item.name, target.second, item.size, item.lastModified)
                        } else {
                            viewModel.onRemoteItemClick(item)
                        }
                    } else {
                        viewModel.onRemoteItemClick(item)
                    }
                }
                RemoteFileExplorerContent(
                    uiState = uiState,
                    onItemClick = streamIfSupported,
                    onCopy = viewModel::copyRemoteItem,
                    onCut = viewModel::cutRemoteItem,
                    onDownload = viewModel::downloadRemoteItem,
                    onDelete = viewModel::openDeleteConfirm,
                    onInfo = viewModel::openInspect,
                    onRequestThumbnail = viewModel::requestThumbnail,
                    onSegmentClick = { path -> viewModel.loadRemoteDirectory(path = path) },
                    onEditServer = { uiState.activeServer?.let { viewModel.openAddConnectionDialog(it) } }
                )
            } else {
                when (selectedTabMode) {
                    NetworkTabMode.REMOTE_CLIENT -> {
                        NetworkDashboardContent(
                            connections = uiState.connections,
                            discoveredServers = uiState.discoveredServers,
                            isScanningLan = uiState.isScanningLan,
                            scanProgress = uiState.scanProgress,
                            scanStatusMessage = uiState.scanStatusMessage,
                            onStartScan = viewModel::startLanScan,
                            onConnectDiscovered = viewModel::connectToDiscoveredServer,
                            onConfigureDiscovered = viewModel::openAddConnectionForDiscovered,
                            onConnect = viewModel::connectToServer,
                            onEdit = { conn -> viewModel.openAddConnectionDialog(conn) },
                            onDelete = viewModel::deleteConnection,
                            onAddClick = { viewModel.openAddConnectionDialog() },
                            onOpenTransfers = { viewModel.toggleTransferSheet(true) },
                            activeTransfersCount = uiState.activeTransfersCount
                        )
                    }
                    NetworkTabMode.FTP_SERVER -> {
                        com.aefiles.es.feature.networkserver.presentation.FtpServerScreen()
                    }
                }
            }

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                    )
                }
            }

            val clip = uiState.universalClipboard
            AnimatedVisibility(
                visible = uiState.activeServer != null && clip != null && !uiState.isTransferSheetOpen,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (uiState.activeTransfersCount > 0) 136.dp else 90.dp, start = 16.dp, end = 16.dp)
            ) {
                if (clip != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = clip.summaryText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = viewModel::pasteToCurrentRemote) {
                                Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Paste Here", fontSize = 12.sp)
                            }
                            IconButton(onClick = viewModel::clearClipboard, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Cancel Paste",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.activeTransfersCount > 0 && !uiState.isTransferSheetOpen,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 90.dp)
            ) {
                ActiveTransfersPill(
                    count = uiState.activeTransfersCount,
                    onClick = { viewModel.toggleTransferSheet(true) }
                )
            }
        }
    }

    if (uiState.isAddDialogOpen) {
        AddServerConnectionDialog(
            initialConnection = uiState.editingConnection,
            isTesting = uiState.isTestingConnection,
            testResult = uiState.testResult,
            onTest = viewModel::testConnection,
            onSave = { conn ->
                viewModel.saveConnection(conn)
                viewModel.connectToServer(conn)
            },
            onDismiss = viewModel::closeAddConnectionDialog
        )
    }

    if (uiState.isTransferSheetOpen) {
        TransferQueueBottomSheet(
            transfers = uiState.transfers,
            onCancelTransfer = viewModel::cancelTransfer,
            onClearCompleted = viewModel::clearCompletedTransfers,
            onDismiss = { viewModel.toggleTransferSheet(false) }
        )
    }

    if (uiState.isCreateFolderDialogOpen) {
        var newFolderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = viewModel::closeCreateFolderDialog,
            title = { Text("New Remote Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newFolderName.isNotBlank()) {
                            viewModel.createRemoteFolder(newFolderName.trim())
                        }
                    },
                    enabled = newFolderName.isNotBlank()
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeCreateFolderDialog) {
                    Text("Cancel")
                }
            }
        )
    }

    if (uiState.itemToInspect != null) {
        val inspectItem = uiState.itemToInspect!!
        val thumbFile = uiState.thumbnailPaths[inspectItem.id]?.let { File(it) }
        val isImage = FileTypeClassifier.supportsRemoteImageThumbnail(inspectItem.isDirectory, inspectItem.extension, inspectItem.name)
        LaunchedEffect(inspectItem.id, thumbFile) {
            if (isImage && thumbFile == null) {
                viewModel.requestThumbnail(inspectItem)
            }
        }
        val inspectExt = FileTypeClassifier.normalizedExtension(inspectItem.extension, inspectItem.name)
        val canStreamInspect = !inspectItem.isDirectory && onOpenRemoteMedia != null && (
            FileTypeClassifier.isVideo(inspectItem.extension, inspectItem.name) ||
            FileTypeClassifier.isAudio(inspectItem.extension, inspectItem.name) ||
            FileTypeClassifier.isImage(inspectItem.extension, inspectItem.name) ||
            inspectExt in FileTypeClassifier.CODE_EXTENSIONS ||
            inspectExt in setOf("txt", "log", "md", "csv")
        )
        RemoteFileInspectDialog(
            item = inspectItem,
            thumbnailFile = thumbFile,
            onStreamOpen = if (canStreamInspect) {
                {
                    viewModel.closeInspect()
                    val target = viewModel.createStreamTarget(inspectItem)
                    if (target != null) {
                        onOpenRemoteMedia?.invoke(target.first, inspectItem.name, target.second, inspectItem.size, inspectItem.lastModified)
                    }
                }
            } else null,
            onDownload = {
                viewModel.closeInspect()
                viewModel.downloadRemoteItem(inspectItem)
            },
            onDismiss = viewModel::closeInspect
        )
    }

    if (uiState.itemToDelete != null) {
        val delItem = uiState.itemToDelete!!
        AlertDialog(
            onDismissRequest = viewModel::closeDeleteConfirm,
            title = { Text("Delete Remote Item") },
            text = { Text("Are you sure you want to permanently delete '" + delItem.name + "' from '" + (uiState.activeServer?.name ?: "") + "'?") },
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteRemoteItem(delItem) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeDeleteConfirm) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun NetworkDashboardContent(
    connections: List<ServerConnection>,
    discoveredServers: List<DiscoveredServer>,
    isScanningLan: Boolean,
    scanProgress: Float,
    scanStatusMessage: String,
    onStartScan: () -> Unit,
    onConnectDiscovered: (DiscoveredServer) -> Unit,
    onConfigureDiscovered: (DiscoveredServer) -> Unit,
    onConnect: (ServerConnection) -> Unit,
    onEdit: (ServerConnection) -> Unit,
    onDelete: (ServerConnection) -> Unit,
    onAddClick: () -> Unit,
    onOpenTransfers: () -> Unit,
    activeTransfersCount: Int
) {
    val isDark = LocalAeGlassTokens.current.isDark

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section: LAN Scanner Hero / Discovered on Network
        item(key = "lan_discovery_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "DISCOVERED ON NETWORK (" + discoveredServers.size + ")",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            fontSize = 11.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (scanStatusMessage.isNotBlank()) {
                        Text(
                            text = scanStatusMessage,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = if (isScanningLan) (if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedButton(
                    onClick = onStartScan,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    if (isScanningLan) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scanning...", fontSize = 11.sp)
                    } else {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scan LAN", fontSize = 11.sp)
                    }
                }
            }
        }

        if (isScanningLan) {
            item(key = "lan_scan_progress") {
                LinearProgressIndicator(
                    progress = { scanProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                )
            }
        }

        if (discoveredServers.isNotEmpty()) {
            items(items = discoveredServers, key = { it.id }) { dev ->
                DiscoveredServerCard(
                    device = dev,
                    onConnect = { onConnectDiscovered(dev) },
                    onConfigure = { onConfigureDiscovered(dev) }
                )
            }
        } else if (!isScanningLan) {
            item(key = "no_discovered") {
                AeGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderShared,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Auto-Discover SMB / FTP Shares",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            )
                            Text(
                                text = "Tap 'Scan LAN' to detect available Windows PCs, NAS, and FTP servers on your Wi-Fi.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Section Title: Saved Connections
        item(key = "connections_header") {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SAVED SERVERS (" + connections.size + ")",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (connections.isEmpty()) {
            item(key = "empty_connections") {
                EmptyStateView(
                    title = "No Saved Servers",
                    description = "Connect to a discovered device above or add a custom SMB share, FTP server, or WebDAV.",
                    actionButtonText = "Add Server Manually",
                    onActionClick = onAddClick,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        } else {
            items(items = connections, key = { it.id }) { conn ->
                ServerConnectionCard(
                    server = conn,
                    onConnect = { onConnect(conn) },
                    onEdit = { onEdit(conn) },
                    onDelete = { onDelete(conn) }
                )
            }
        }
    }
}

@Composable
private fun RemoteFileExplorerContent(
    uiState: NetworkUiState,
    onItemClick: (RemoteFileItem) -> Unit,
    onCopy: (RemoteFileItem) -> Unit,
    onCut: (RemoteFileItem) -> Unit,
    onDownload: (RemoteFileItem) -> Unit,
    onDelete: (RemoteFileItem) -> Unit,
    onInfo: (RemoteFileItem) -> Unit,
    onRequestThumbnail: (RemoteFileItem) -> Unit,
    onSegmentClick: (String) -> Unit,
    onEditServer: () -> Unit
) {
    val isDark = LocalAeGlassTokens.current.isDark

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Path Segment Breadcrumb Bar (horizontally scrollable for deep paths)
        item(key = "remote_breadcrumbs") {
            AeGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderShared,
                        contentDescription = null,
                        tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))

                    uiState.pathSegments.forEachIndexed { idx, (label, path) ->
                        val isLast = idx == uiState.pathSegments.lastIndex
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            ),
                            color = if (isLast) {
                                if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                            } else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.clickable { onSegmentClick(path) }
                        )
                        if (!isLast) {
                            Text(
                                text = " > ",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Directories Section
        if (uiState.directories.isNotEmpty()) {
            item(key = "remote_dir_header") {
                Text(
                    text = "DIRECTORIES (" + uiState.directories.size + ")",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }

            if (uiState.isGridView) {
                items(
                    items = uiState.directories.chunked(2),
                    key = { row -> "dir_row_" + row.joinToString("_") { it.id } }
                ) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { dir ->
                            RemoteGridItemCard(
                                item = dir,
                                thumbnailFile = null,
                                onRequestThumbnail = {},
                                onClick = { onItemClick(dir) },
                                onCopy = { onCopy(dir) },
                                onCut = { onCut(dir) },
                                onDownload = { onDownload(dir) },
                                onDelete = { onDelete(dir) },
                                onInfo = { onInfo(dir) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(items = uiState.directories, key = { it.id }) { dir ->
                    RemoteItemCard(
                        item = dir,
                        onClick = { onItemClick(dir) },
                        onCopy = { onCopy(dir) },
                        onCut = { onCut(dir) },
                        onDownload = { onDownload(dir) },
                        onDelete = { onDelete(dir) },
                        onInfo = { onInfo(dir) }
                    )
                }
            }
        }

        // Files Section
        if (uiState.files.isNotEmpty()) {
            item(key = "remote_files_header") {
                Text(
                    text = "REMOTE FILES (" + uiState.files.size + ")",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }

            if (uiState.isGridView) {
                items(
                    items = uiState.files.chunked(2),
                    key = { row -> "file_row_" + row.joinToString("_") { it.id } }
                ) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { file ->
                            val thumbFile = uiState.thumbnailPaths[file.id]?.let { File(it) }
                            RemoteGridItemCard(
                                item = file,
                                thumbnailFile = thumbFile,
                                onRequestThumbnail = { onRequestThumbnail(file) },
                                onClick = { onItemClick(file) },
                                onCopy = { onCopy(file) },
                                onCut = { onCut(file) },
                                onDownload = { onDownload(file) },
                                onDelete = { onDelete(file) },
                                onInfo = { onInfo(file) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(items = uiState.files, key = { it.id }) { file ->
                    val thumbFile = uiState.thumbnailPaths[file.id]?.let { File(it) }
                    RemoteItemCard(
                        item = file,
                        thumbnailFile = thumbFile,
                        onRequestThumbnail = { onRequestThumbnail(file) },
                        onClick = { onItemClick(file) },
                        onCopy = { onCopy(file) },
                        onCut = { onCut(file) },
                        onDownload = { onDownload(file) },
                        onDelete = { onDelete(file) },
                        onInfo = { onInfo(file) }
                    )
                }
            }
        }

        val error = uiState.errorMessage
        if (!uiState.isLoading && error != null) {
            item(key = "remote_error") {
                AeGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Could not load remote folder",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        )
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onEditServer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Edit / Sign In", fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onSegmentClick(uiState.currentRemotePath) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Retry", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        } else if (!uiState.isLoading && uiState.directories.isEmpty() && uiState.files.isEmpty()) {
            item(key = "remote_empty") {
                EmptyStateView(
                    title = "Remote Folder is Empty",
                    description = "Upload files from local storage or create a new folder.",
                    actionButtonText = "Refresh",
                    onActionClick = { onSegmentClick(uiState.currentRemotePath) },
                    modifier = Modifier.padding(top = 30.dp)
                )
            }
        }
    }
}

@Composable
private fun RemoteFileInspectDialog(
    item: RemoteFileItem,
    thumbnailFile: File?,
    onStreamOpen: (() -> Unit)? = null,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalAeGlassTokens.current.isDark
    val tokens = resolveFileVisualTokens(
        isDirectory = item.isDirectory,
        extension = item.extension,
        isDark = isDark,
        name = item.name
    )
    val sdf = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault())
    val modifiedText = if (item.lastModified > 0) sdf.format(Date(item.lastModified)) else "Unknown"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (thumbnailFile != null) 200.dp else 96.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.containerBackground),
                    contentAlignment = Alignment.Center
                ) {
                    if (thumbnailFile != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(thumbnailFile)
                                .crossfade(true)
                                .build(),
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = tokens.icon,
                            contentDescription = null,
                            tint = tokens.tint,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
                Text(
                    text = "Size: ${item.formattedSize}\nModified: $modifiedText\nPath: ${item.path}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            if (!item.isDirectory) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onStreamOpen != null) {
                        OutlinedButton(onClick = onStreamOpen) {
                            Text("Open")
                        }
                    }
                    Button(onClick = onDownload) {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Download")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun RemoteExplorerTopBar(
    server: ServerConnection,
    isGridView: Boolean,
    onToggleViewMode: () -> Unit,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onCreateFolder: () -> Unit,
    onOpenTransfers: () -> Unit,
    activeTransfersCount: Int
) {
    val isDark = LocalAeGlassTokens.current.isDark

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            IconButton(onClick = onNavigateUp, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = server.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    TechBadge(
                        text = server.protocol.name,
                        backgroundColor = if (isDark) Color(0xFF0C4A6E) else Color(0xFFE0F2FE),
                        contentColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                    )
                }
                Text(
                    text = buildString {
                        append("${server.host}:${server.port}")
                        if (server.shareName.isNotBlank()) {
                            append(" • /${server.shareName.trim('/')}")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleViewMode, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (isGridView) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                    contentDescription = if (isGridView) "List View" else "Grid View",
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(onClick = onCreateFolder, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.CreateNewFolder, contentDescription = "New Folder", modifier = Modifier.size(20.dp))
            }

            IconButton(onClick = onRefresh, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh", modifier = Modifier.size(20.dp))
            }

            IconButton(onClick = onOpenTransfers, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Outlined.SyncAlt,
                    contentDescription = "Transfers",
                    tint = if (activeTransfersCount > 0) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveTransfersPill(
    count: Int,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF0284C7),
        contentColor = Color.White,
        shadowElevation = 6.dp,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$count Active Transfer(s)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp)
            )
        }
    }
}
