package com.aefiles.es.feature.networkclient.presentation.components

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aefiles.es.core.ui.components.FileExtensionPill
import com.aefiles.es.core.ui.components.FileTypeClassifier
import com.aefiles.es.core.ui.components.VideoPlayOverlay
import com.aefiles.es.core.ui.components.resolveFileVisualTokens
import com.aefiles.es.core.ui.theme.LocalAeGlassTokens
import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RemoteItemCard(
    item: RemoteFileItem,
    thumbnailFile: File? = null,
    onRequestThumbnail: () -> Unit = {},
    onClick: () -> Unit,
    onCopy: () -> Unit = {},
    onCut: () -> Unit = {},
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    onInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassTokens = LocalAeGlassTokens.current
    val isDark = glassTokens.isDark
    var isMenuOpen by remember { mutableStateOf(false) }

    val tokens = resolveFileVisualTokens(
        isDirectory = item.isDirectory,
        extension = item.extension,
        isDark = isDark,
        name = item.name
    )
    val isImageFile = FileTypeClassifier.supportsRemoteImageThumbnail(item.isDirectory, item.extension, item.name)
    val isVideoFile = FileTypeClassifier.isVideo(item.extension, item.name)
    val extBadge = FileTypeClassifier.badgeLabel(item.isDirectory, item.extension, item.name)

    LaunchedEffect(item.id, thumbnailFile) {
        if (isImageFile && thumbnailFile == null) {
            onRequestThumbnail()
        }
    }

    val cardBg = if (glassTokens.isGlassEnabled) {
        if (isDark) Color(0xFF141E30).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.90f)
    } else {
        if (isDark) Color(0xFF101829) else Color.White
    }
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFDCE5F2)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(0.9.dp, cardBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(tokens.containerBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tokens.icon,
                    contentDescription = null,
                    tint = tokens.tint,
                    modifier = Modifier.size(22.dp)
                )

                if (thumbnailFile != null) {
                    var loaded by remember(thumbnailFile.absolutePath) { mutableStateOf(false) }
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(thumbnailFile)
                            .size(160)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        onSuccess = { loaded = true },
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(13.dp))
                            .alpha(if (loaded) 1f else 0f)
                    )
                } else if (isVideoFile) {
                    VideoPlayOverlay(size = 18.dp)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (extBadge != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        FileExtensionPill(label = extBadge, accentColor = tokens.tint)
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                val dateStr = if (item.lastModified > 0) sdf.format(Date(item.lastModified)) else "Remote"

                Text(
                    text = "${item.formattedSize} • $dateStr",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!item.isDirectory) {
                IconButton(onClick = onDownload, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.CloudDownload,
                        contentDescription = "Download to Local",
                        tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box {
                IconButton(onClick = { isMenuOpen = true }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "More",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
                    if (!item.isDirectory) {
                        DropdownMenuItem(
                            text = { Text("Download to Local") },
                            onClick = {
                                isMenuOpen = false
                                onDownload()
                            },
                            leadingIcon = { Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Copy") },
                        onClick = {
                            isMenuOpen = false
                            onCopy()
                        },
                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    DropdownMenuItem(
                        text = { Text("Move / Cut") },
                        onClick = {
                            isMenuOpen = false
                            onCut()
                        },
                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    DropdownMenuItem(
                        text = { Text("Properties") },
                        onClick = {
                            isMenuOpen = false
                            onInfo()
                        },
                        leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            isMenuOpen = false
                            onDelete()
                        },
                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        }
    }
}
