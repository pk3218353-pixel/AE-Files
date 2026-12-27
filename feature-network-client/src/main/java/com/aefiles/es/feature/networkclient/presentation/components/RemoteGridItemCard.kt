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

@Composable
fun RemoteGridItemCard(
    item: RemoteFileItem,
    thumbnailFile: File?,
    onRequestThumbnail: () -> Unit,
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
            .clip(RoundedCornerShape(20.dp))
            .border(0.9.dp, cardBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (item.isDirectory) tokens.containerBackground else tokens.containerBackground.copy(alpha = if (isDark) 0.45f else 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tokens.icon,
                    contentDescription = null,
                    tint = tokens.tint,
                    modifier = Modifier.size(40.dp)
                )

                if (thumbnailFile != null) {
                    var loaded by remember(thumbnailFile.absolutePath) { mutableStateOf(false) }
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(thumbnailFile)
                            .size(320)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        onSuccess = { loaded = true },
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (loaded) 1f else 0f)
                    )
                } else if (isVideoFile) {
                    VideoPlayOverlay(size = 32.dp)
                }

                if (extBadge != null) {
                    FileExtensionPill(
                        label = extBadge,
                        accentColor = if (thumbnailFile != null) Color.White else tokens.tint,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .then(
                                if (thumbnailFile != null) {
                                    Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.50f))
                                } else {
                                    Modifier
                                }
                            )
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.formattedSize,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        maxLines = 1
                    )

                    Box {
                        IconButton(
                            onClick = { isMenuOpen = true },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = "More",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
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
    }
}
