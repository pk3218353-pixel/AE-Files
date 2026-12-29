package com.aefiles.es.tv

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aefiles.es.core.data.model.FileCategory
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.ui.theme.AeTheme
import com.aefiles.es.feature.appmanager.presentation.AppManagerScreen
import com.aefiles.es.feature.archive.presentation.ArchiveBrowserScreen
import com.aefiles.es.feature.localfiles.presentation.LocalFilesViewModel
import com.aefiles.es.feature.mediaviewer.data.util.TextFileHelper
import com.aefiles.es.feature.mediaviewer.domain.model.MediaItem
import com.aefiles.es.feature.mediaviewer.domain.model.MediaType
import com.aefiles.es.feature.mediaviewer.presentation.UniversalMediaViewerScreen
import com.aefiles.es.feature.networkclient.presentation.NetworkScreen
import com.aefiles.es.feature.networkclient.presentation.NetworkViewModel
import com.aefiles.es.feature.storageanalyzer.presentation.StorageAnalyzerScreen
import com.aefiles.es.tv.ui.TvLocalFilesScreen
import dagger.hilt.android.AndroidEntryPoint
import java.io.File

private enum class TvTab(val label: String, val icon: ImageVector) {
    FILES("Local Files", Icons.Outlined.Folder),
    NETWORK("Network", Icons.Outlined.Language),
    STORAGE("Storage", Icons.Outlined.PieChart),
    APPS("Apps", Icons.Outlined.Apps)
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AeTheme {
                val context = LocalContext.current
                val localFilesViewModel: LocalFilesViewModel = hiltViewModel()
                val networkViewModel: NetworkViewModel = hiltViewModel()

                var currentTab by remember { mutableStateOf(TvTab.FILES) }
                var activeMedia by remember { mutableStateOf<MediaItem?>(null) }
                var activeArchive by remember { mutableStateOf<File?>(null) }

                val openRemoteMedia: (Uri, String, String, Long, Long) -> Unit = { uri, name, mimeType, size, lastModified ->
                    val mediaType = when {
                        mimeType.startsWith("image/") -> MediaType.IMAGE
                        mimeType.startsWith("video/") -> MediaType.VIDEO
                        mimeType.startsWith("audio/") -> MediaType.AUDIO
                        mimeType.startsWith("text/") || TextFileHelper.isTextFile(name) -> MediaType.TEXT
                        else -> MediaType.OTHER
                    }
                    activeMedia = MediaItem(
                        uri = uri,
                        name = name,
                        path = null,
                        mediaType = mediaType,
                        mimeType = mimeType,
                        size = size,
                        lastModified = lastModified
                    )
                }

                val pasteRemoteToLocal: (String) -> Unit = { destPath ->
                    Toast.makeText(
                        context,
                        "Starting transfer to ${File(destPath).name.ifBlank { "Local Storage" }}...",
                        Toast.LENGTH_SHORT
                    ).show()
                    networkViewModel.pasteRemoteToLocal(destPath) {
                        localFilesViewModel.refresh()
                        Toast.makeText(context, "Paste complete", Toast.LENGTH_SHORT).show()
                    }
                }

                val isOverlayActive = activeMedia != null || activeArchive != null

                BackHandler(enabled = !isOverlayActive && currentTab != TvTab.FILES) {
                    currentTab = TvTab.FILES
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF070D1A))
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        TvNavBar(
                            currentTab = currentTab,
                            onSelectTab = { currentTab = it }
                        )
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (currentTab) {
                                TvTab.FILES -> TvLocalFilesScreen(
                                    onOpenFile = { item ->
                                        toMediaItem(item)?.let { activeMedia = it }
                                    },
                                    onOpenArchive = { file -> activeArchive = file },
                                    onPasteRemoteToLocal = pasteRemoteToLocal,
                                    viewModel = localFilesViewModel
                                )
                                TvTab.NETWORK -> NetworkScreen(
                                    onOpenRemoteMedia = openRemoteMedia,
                                    viewModel = networkViewModel
                                )
                                TvTab.STORAGE -> StorageAnalyzerScreen(
                                    onBack = { currentTab = TvTab.FILES },
                                    onOpenMedia = { media -> activeMedia = media }
                                )
                                TvTab.APPS -> AppManagerScreen(
                                    onBack = { currentTab = TvTab.FILES }
                                )
                            }
                        }
                    }

                    // Overlay BackHandler placed after tab content so overlays always take precedence
                    BackHandler(enabled = isOverlayActive) {
                        when {
                            activeMedia != null -> activeMedia = null
                            activeArchive != null -> activeArchive = null
                        }
                    }

                    activeArchive?.let { archiveFile ->
                        ArchiveBrowserScreen(
                            archiveFile = archiveFile,
                            onBack = { activeArchive = null },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    activeMedia?.let { media ->
                        UniversalMediaViewerScreen(
                            mediaItem = media,
                            onBack = { activeMedia = null },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    private fun toMediaItem(item: StorageItem): MediaItem? {
        val type = when {
            item.category == FileCategory.IMAGE -> MediaType.IMAGE
            item.category == FileCategory.VIDEO -> MediaType.VIDEO
            item.category == FileCategory.AUDIO -> MediaType.AUDIO
            item.category == FileCategory.CODE -> MediaType.TEXT
            TextFileHelper.isTextFile(item.name) -> MediaType.TEXT
            else -> null
        } ?: return null

        return MediaItem(
            uri = item.uriString?.let { Uri.parse(it) } ?: Uri.fromFile(File(item.path)),
            name = item.name,
            path = item.path,
            mediaType = type,
            mimeType = item.mimeType ?: "application/octet-stream",
            size = item.size,
            lastModified = item.lastModified
        )
    }
}

@Composable
private fun TvNavBar(
    currentTab: TvTab,
    onSelectTab: (TvTab) -> Unit
) {
    val firstTabFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { firstTabFocusRequester.requestFocus() }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TvTab.entries.forEachIndexed { index, tab ->
            val selected = tab == currentTab
            var focused by remember { mutableStateOf(false) }
            val shape = RoundedCornerShape(14.dp)
            Surface(
                shape = shape,
                color = when {
                    focused -> Color(0xFF0284C7)
                    selected -> Color(0xFF0C4A6E)
                    else -> Color(0xFF131D2A)
                },
                border = BorderStroke(
                    width = if (focused) 3.dp else 1.dp,
                    color = if (focused) Color(0xFF7DD3FC) else Color(0xFF1E2F45)
                ),
                modifier = Modifier
                    .scale(if (focused) 1.06f else 1.0f)
                    .then(if (index == 0) Modifier.focusRequester(firstTabFocusRequester) else Modifier)
                    .clip(shape)
                    .onFocusChanged { focused = it.hasFocus }
                    .clickable { onSelectTab(tab) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = if (focused || selected) Color.White else Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tab.label,
                        color = if (focused || selected) Color.White else Color(0xFF94A3B8),
                        fontSize = 13.sp,
                        fontWeight = if (focused || selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
