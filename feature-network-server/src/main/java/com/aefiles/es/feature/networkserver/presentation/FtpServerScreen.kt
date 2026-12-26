package com.aefiles.es.feature.networkserver.presentation

import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aefiles.es.feature.networkserver.presentation.components.ActiveSessionsCard
import com.aefiles.es.feature.networkserver.presentation.components.LiveActivityLogCard
import com.aefiles.es.feature.networkserver.presentation.components.ServerConfigCard
import com.aefiles.es.feature.networkserver.presentation.components.ServerStatusHeader
import com.aefiles.es.feature.networkserver.presentation.components.ServerUrlQrCard
import java.io.File

@Composable
fun FtpServerScreen(
    modifier: Modifier = Modifier,
    viewModel: FtpServerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val openFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val docId = uri.lastPathSegment ?: ""
            val displayName = if (docId.contains(":")) docId.substringAfter(":") else "Selected Folder"
            val defaultPath = Environment.getExternalStorageDirectory().absolutePath
            viewModel.setRootFolder(defaultPath, displayName)
        }
    }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Status Header & Control Banner
            item {
                ServerStatusHeader(
                    isRunning = uiState.isRunning,
                    isStarting = uiState.isStarting,
                    uptime = uiState.formattedUptime,
                    clientsCount = uiState.serverState.activeClientsCount,
                    downloadsCount = uiState.serverState.totalDownloads,
                    uploadsCount = uiState.serverState.totalUploads,
                    onToggle = { viewModel.toggleServer() }
                )
            }

            // 2. Active Server URL & QR Code Card (When running)
            if (uiState.isRunning && uiState.serverState.ftpUrl != null) {
                item {
                    ServerUrlQrCard(
                        ftpUrl = uiState.serverState.ftpUrl!!,
                        qrBitmap = uiState.qrBitmap,
                        anonymous = uiState.serverState.anonymousAccess,
                        username = uiState.serverState.username
                    )
                }

                // 3. Connected Clients
                item {
                    ActiveSessionsCard(
                        sessions = uiState.serverState.activeSessions
                    )
                }
            }

            // 4. Server Configuration Card
            item {
                ServerConfigCard(
                    config = uiState.config,
                    isServerRunning = uiState.isRunning,
                    onPortChange = { viewModel.setPort(it) },
                    onAnonymousChange = { viewModel.setAnonymous(it) },
                    onCredentialsChange = { u, p -> viewModel.setCredentials(u, p) },
                    onAllowWriteChange = { viewModel.setAllowWrite(it) },
                    onPickFolder = {
                        openFolderLauncher.launch(null)
                    }
                )
            }

            // 5. Live Activity Feed (When running or has events)
            if (uiState.serverState.recentEvents.isNotEmpty() || uiState.isRunning) {
                item {
                    LiveActivityLogCard(
                        events = uiState.serverState.recentEvents,
                        onClear = { viewModel.clearEvents() }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
