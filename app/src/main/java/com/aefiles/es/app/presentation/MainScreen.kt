package com.aefiles.es.app.presentation

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.aefiles.es.app.presentation.settings.SettingsScreen
import com.aefiles.es.core.data.model.FileCategory
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.ui.adaptive.AdaptiveTwoPaneLayout
import com.aefiles.es.core.ui.theme.LocalAeGlassTokens
import com.aefiles.es.feature.appmanager.presentation.AppManagerScreen
import com.aefiles.es.feature.archive.presentation.ArchiveBrowserScreen
import com.aefiles.es.feature.localfiles.presentation.LocalFilesScreen
import com.aefiles.es.feature.localfiles.presentation.LocalFilesViewModel
import com.aefiles.es.feature.mediaviewer.data.util.TextFileHelper
import com.aefiles.es.feature.mediaviewer.domain.model.MediaItem
import com.aefiles.es.feature.mediaviewer.domain.model.MediaType
import com.aefiles.es.feature.mediaviewer.presentation.UniversalMediaViewerScreen
import com.aefiles.es.feature.networkclient.presentation.NetworkScreen
import com.aefiles.es.feature.networkclient.presentation.NetworkViewModel
import com.aefiles.es.feature.storageanalyzer.presentation.StorageAnalyzerScreen
import java.io.File

enum class MainTab(val label: String, val icon: ImageVector) {
    FILES("Files", Icons.Outlined.Folder),
    NETWORK("Network", Icons.Outlined.Language),
    SETTINGS("Settings", Icons.Outlined.Settings)
}

@Composable
fun MainScreen(
    windowWidthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    initialMediaItem: MediaItem? = null,
    onClearInitialMedia: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var currentTab by remember { mutableStateOf(MainTab.FILES) }
    val context = LocalContext.current
    val isDark = LocalAeGlassTokens.current.isDark
    val localFilesViewModel: LocalFilesViewModel = hiltViewModel()
    val networkViewModel: NetworkViewModel = hiltViewModel()

    val pasteRemoteToLocal: (String) -> Unit = { destPath ->
        Toast.makeText(context, "Starting transfer to ${File(destPath).name.ifBlank { "Local Storage" }}...", Toast.LENGTH_SHORT).show()
        networkViewModel.pasteRemoteToLocal(destPath) {
            localFilesViewModel.refresh()
            Toast.makeText(context, "Paste complete", Toast.LENGTH_SHORT).show()
        }
    }

    var activeArchiveFile by remember { mutableStateOf<File?>(null) }
    var activeViewerMedia by remember { mutableStateOf<MediaItem?>(initialMediaItem) }
    var showStorageAnalyzer by remember { mutableStateOf(false) }
    var showAppManager by remember { mutableStateOf(false) }

    var lastBackPressTime by remember { mutableLongStateOf(0L) }

    val handleDoubleBackExit: () -> Unit = {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastBackPressTime < 2000L) {
            (context as? Activity)?.finish()
        } else {
            lastBackPressTime = currentTime
            Toast.makeText(context, "Press back again to exit AeFiles", Toast.LENGTH_SHORT).show()
        }
    }

    val openRemoteMedia: (Uri, String, String, Long, Long) -> Unit = { uri, name, mimeType, size, lastModified ->
        val mediaType = when {
            mimeType.startsWith("image/") -> MediaType.IMAGE
            mimeType.startsWith("video/") -> MediaType.VIDEO
            mimeType.startsWith("audio/") -> MediaType.AUDIO
            mimeType.startsWith("text/") || TextFileHelper.isTextFile(name) -> MediaType.TEXT
            else -> MediaType.OTHER
        }
        activeViewerMedia = MediaItem(
            uri = uri,
            name = name,
            path = null,
            mediaType = mediaType,
            mimeType = mimeType,
            size = size,
            lastModified = lastModified
        )
    }

    val isOverlayActive = activeArchiveFile != null ||
            activeViewerMedia != null ||
            showStorageAnalyzer ||
            showAppManager

    // Top-level back handler for tabs (overlays override this below MainTab content)
    BackHandler(enabled = !isOverlayActive) {
        if (currentTab != MainTab.FILES) {
            currentTab = MainTab.FILES
        } else {
            handleDoubleBackExit()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Main Tab Content
        Box(modifier = Modifier.fillMaxSize()) {
            when (currentTab) {
                MainTab.FILES -> AdaptiveTwoPaneLayout(
                    widthSizeClass = windowWidthSizeClass,
                    primaryPane = { paneModifier ->
                        LocalFilesScreen(
                            onOpenFile = { storageItem ->
                                val mediaType = when {
                                    storageItem.category == FileCategory.IMAGE -> MediaType.IMAGE
                                    storageItem.category == FileCategory.VIDEO -> MediaType.VIDEO
                                    storageItem.category == FileCategory.AUDIO -> MediaType.AUDIO
                                    storageItem.category == FileCategory.CODE -> MediaType.TEXT
                                    TextFileHelper.isTextFile(storageItem.name) -> MediaType.TEXT
                                    else -> when (storageItem.extension.lowercase()) {
                                        "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "svg" -> MediaType.IMAGE
                                        "mp4", "mkv", "avi", "mov", "webm", "flv", "3gp", "ts" -> MediaType.VIDEO
                                        "mp3", "wav", "flac", "aac", "ogg", "m4a", "wma" -> MediaType.AUDIO
                                        else -> null
                                    }
                                }

                                if (mediaType != null) {
                                    val uri = storageItem.uriString?.let { Uri.parse(it) }
                                        ?: Uri.fromFile(File(storageItem.path))
                                    activeViewerMedia = MediaItem(
                                        uri = uri,
                                        name = storageItem.name,
                                        path = storageItem.path,
                                        mediaType = mediaType,
                                        mimeType = storageItem.mimeType ?: "application/octet-stream",
                                        size = storageItem.size,
                                        lastModified = storageItem.lastModified
                                    )
                                } else {
                                    openExternalFile(context, storageItem)
                                }
                            },
                            onOpenArchive = { archiveFile -> activeArchiveFile = archiveFile },
                            onStorageAnalyzerClick = { showStorageAnalyzer = true },
                            onAppManagerClick = { showAppManager = true },
                            onDoubleBackExit = handleDoubleBackExit,
                            onPasteRemoteToLocal = pasteRemoteToLocal,
                            viewModel = localFilesViewModel,
                            modifier = paneModifier
                        )
                    },
                    secondaryPane = { paneModifier ->
                        Box(modifier = paneModifier) {
                            NetworkScreen(
                                onDoubleBackExit = handleDoubleBackExit,
                                onOpenRemoteMedia = openRemoteMedia,
                                viewModel = networkViewModel
                            )
                        }
                    },
                    primaryPaneWeight = 1.0f,
                    secondaryPaneWeight = 1.0f
                )
                MainTab.NETWORK -> NetworkScreen(
                    onDoubleBackExit = handleDoubleBackExit,
                    onOpenRemoteMedia = openRemoteMedia,
                    viewModel = networkViewModel
                )
                MainTab.SETTINGS -> SettingsScreen()
            }
        }

        // Floating Frosted Glass Bottom Navigation Bar
        if (!isOverlayActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val navBarBg = if (isDark) {
                    Color(0xFF10192B).copy(alpha = 0.86f)
                } else {
                    Color(0xFFFFFFFF).copy(alpha = 0.88f)
                }

                val navBarBorder = if (isDark) {
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.16f), Color(0xFF283A58).copy(alpha = 0.45f))
                    )
                } else {
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(Color.White, Color(0xFFD2DFEE))
                    )
                }

                val navBarShadowSpot = if (isDark) {
                    Color(0xFF000000).copy(alpha = 0.45f)
                } else {
                    Color(0x1F0F172A)
                }

                Surface(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .height(64.dp)
                        .shadow(
                            elevation = if (isDark) 14.dp else 12.dp,
                            shape = RoundedCornerShape(32.dp),
                            ambientColor = navBarShadowSpot,
                            spotColor = navBarShadowSpot
                        ),
                    shape = RoundedCornerShape(32.dp),
                    color = navBarBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, navBarBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MainTab.entries.forEach { tab ->
                            val isSelected = tab == currentTab
                            val interactionSource = remember { MutableInteractionSource() }

                            if (isSelected) {
                                val activePillBg = if (isDark) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(activePillBg)
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null
                                        ) { currentTab = tab }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            } else {
                                val inactiveTextColor = if (isDark) {
                                    Color(0xFF94A3B8)
                                } else {
                                    Color(0xFF64748B)
                                }

                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null
                                        ) { currentTab = tab }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = inactiveTextColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 10.sp
                                        ),
                                        color = inactiveTextColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Overlay back handler placed after MainTab so it takes precedence over LocalFiles/Network handlers
        BackHandler(enabled = isOverlayActive) {
            when {
                activeViewerMedia != null -> {
                    activeViewerMedia = null
                    onClearInitialMedia()
                }
                activeArchiveFile != null -> activeArchiveFile = null
                showStorageAnalyzer -> showStorageAnalyzer = false
                showAppManager -> showAppManager = false
            }
        }

        // Fullscreen Built-in Archive Browser Overlay
        AnimatedVisibility(
            visible = activeArchiveFile != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            activeArchiveFile?.let { archiveFile ->
                ArchiveBrowserScreen(
                    archiveFile = archiveFile,
                    onBack = { activeArchiveFile = null },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Fullscreen Storage Analyzer Screen Overlay
        AnimatedVisibility(
            visible = showStorageAnalyzer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            StorageAnalyzerScreen(
                onBack = { showStorageAnalyzer = false },
                onOpenMedia = { mediaItem ->
                    activeViewerMedia = mediaItem
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Fullscreen App Manager Screen Overlay
        AnimatedVisibility(
            visible = showAppManager,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            AppManagerScreen(
                onBack = { showAppManager = false },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Fullscreen Built-in Media Viewer Overlay
        AnimatedVisibility(
            visible = activeViewerMedia != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            activeViewerMedia?.let { media ->
                UniversalMediaViewerScreen(
                    mediaItem = media,
                    onBack = {
                        activeViewerMedia = null
                        onClearInitialMedia()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

private fun openExternalFile(context: Context, item: StorageItem) {
    try {
        val file = File(item.path)
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, item.mimeType ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Open with"))
    } catch (e: Exception) {
        Toast.makeText(context, "Cannot open file: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
