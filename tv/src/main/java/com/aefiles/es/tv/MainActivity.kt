package com.aefiles.es.tv

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aefiles.es.core.data.model.FileCategory
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.ui.theme.AeTheme
import com.aefiles.es.feature.mediaviewer.data.util.TextFileHelper
import com.aefiles.es.feature.mediaviewer.domain.model.MediaItem
import com.aefiles.es.feature.mediaviewer.domain.model.MediaType
import com.aefiles.es.feature.mediaviewer.presentation.UniversalMediaViewerScreen
import com.aefiles.es.feature.networkclient.presentation.NetworkScreen
import com.aefiles.es.tv.ui.TvLocalFilesScreen
import dagger.hilt.android.AndroidEntryPoint
import java.io.File

private enum class TvTab(val label: String, val icon: ImageVector) {
    FILES("Local Files", Icons.Outlined.Folder),
    NETWORK("Network (SMB / FTP / WebDAV / SFTP)", Icons.Outlined.Language)
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AeTheme {
                var currentTab by remember { mutableStateOf(TvTab.FILES) }
                var activeMedia by remember { mutableStateOf<MediaItem?>(null) }

                BackHandler(enabled = activeMedia != null || currentTab != TvTab.FILES) {
                    when {
                        activeMedia != null -> activeMedia = null
                        currentTab != TvTab.FILES -> currentTab = TvTab.FILES
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF070D1A))
                ) {
                    if (activeMedia != null) {
                        UniversalMediaViewerScreen(
                            mediaItem = activeMedia!!,
                            onBack = { activeMedia = null },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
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
                                        }
                                    )
                                    TvTab.NETWORK -> NetworkScreen()
                                }
                            }
                        }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TvTab.entries.forEach { tab ->
            val selected = tab == currentTab
            var focused by remember { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = when {
                    focused -> Color(0xFF0284C7)
                    selected -> Color(0xFF0C4A6E)
                    else -> Color(0xFF131D2A)
                },
                border = BorderStroke(
                    width = if (focused) 2.dp else 1.dp,
                    color = if (focused) Color(0xFF38BDF8) else Color(0xFF1E2F45)
                ),
                modifier = Modifier
                    .focusable()
                    .onFocusChanged { focused = it.isFocused }
                    .clickable { onSelectTab(tab) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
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
