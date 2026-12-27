package com.aefiles.es.feature.localfiles.presentation.components

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Unarchive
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.ui.components.FileExtensionPill
import com.aefiles.es.core.ui.components.FileTypeClassifier
import com.aefiles.es.core.ui.components.VideoPlayOverlay
import com.aefiles.es.core.ui.theme.LocalAeGlassTokens
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StorageGridItemCard(
    item: StorageItem,
    isSelected: Boolean,
    isMultiSelectMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onInfo: () -> Unit,
    onOpenWith: () -> Unit,
    onShare: () -> Unit,
    onExtract: (() -> Unit)? = null,
    onCompress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val isDark = LocalAeGlassTokens.current.isDark
    val glassTokens = LocalAeGlassTokens.current
    val (iconVector, iconTint, iconContainerBg) = getItemVisualTokens(item, isDark)

    val cardBg = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.10f)
    } else {
        if (glassTokens.isGlassEnabled) {
            if (isDark) Color(0xFF141E30).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.90f)
        } else {
            if (isDark) Color(0xFF101829) else Color.White
        }
    }

    val cardBorder = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFDCE5F2)
    }

    val isArchiveFile = !item.isDirectory && FileTypeClassifier.isArchive(item.extension, item.name)
    val isVideoFile = !item.isDirectory && FileTypeClassifier.isVideo(item.extension, item.name)
    val isApkFile = !item.isDirectory && item.extension.equals("apk", ignoreCase = true)
    val isThumbnailSupported = FileTypeClassifier.supportsLocalThumbnail(item.isDirectory, item.extension, item.name)
    val extBadge = FileTypeClassifier.badgeLabel(item.isDirectory, item.extension, item.name)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(if (isSelected) 1.5.dp else 0.9.dp, cardBorder, RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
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
                    .background(if (item.isDirectory) iconContainerBg else iconContainerBg.copy(alpha = if (isDark) 0.45f else 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                val context = LocalContext.current
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(40.dp)
                )

                if (isApkFile) {
                    var apkBitmap by remember(item.path) { mutableStateOf<Bitmap?>(ApkIconLoader.getCached(item.path)) }
                    LaunchedEffect(item.path) {
                        if (apkBitmap == null) {
                            apkBitmap = ApkIconLoader.loadIcon(context, item.path)
                        }
                    }
                    apkBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                } else if (isThumbnailSupported) {
                    var isImageLoaded by remember(item.path) { mutableStateOf(false) }
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(File(item.path))
                            .size(320)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        onSuccess = { isImageLoaded = true },
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (isImageLoaded) 1f else 0f)
                    )
                    if (isVideoFile && isImageLoaded) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.22f))
                        )
                        VideoPlayOverlay(size = 34.dp)
                    }
                }

                if (extBadge != null) {
                    FileExtensionPill(
                        label = extBadge,
                        accentColor = if (isVideoFile || FileTypeClassifier.isImage(item.extension, item.name)) Color.White else iconTint,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .then(
                                if (isVideoFile || FileTypeClassifier.isImage(item.extension, item.name)) {
                                    Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.50f))
                                } else {
                                    Modifier
                                }
                            )
                    )
                }

                if (isMultiSelectMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) {
                                if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                            } else {
                                Color.White.copy(alpha = 0.8f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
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
                    val sizeOrCount = if (item.isDirectory) {
                        val count = item.childrenCount ?: 0
                        if (count == 0) "0 items" else "$count items"
                    } else {
                        item.formattedSize
                    }

                    Text(
                        text = sizeOrCount,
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

                        DropdownMenu(
                            expanded = isMenuOpen,
                            onDismissRequest = { isMenuOpen = false }
                        ) {
                            if (isArchiveFile && onExtract != null) {
                                DropdownMenuItem(
                                    text = { Text("Extract Archive...") },
                                    onClick = {
                                        isMenuOpen = false
                                        onExtract()
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                )
                            }
                            if (onCompress != null) {
                                DropdownMenuItem(
                                    text = { Text("Compress to Archive...") },
                                    onClick = {
                                        isMenuOpen = false
                                        onCompress()
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                )
                            }
                            if (!item.isDirectory) {
                                DropdownMenuItem(
                                    text = { Text("Open with...") },
                                    onClick = {
                                        isMenuOpen = false
                                        onOpenWith()
                                    },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Share") },
                                    onClick = {
                                        isMenuOpen = false
                                        onShare()
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Properties") },
                                onClick = {
                                    isMenuOpen = false
                                    onInfo()
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Rename") },
                                onClick = {
                                    isMenuOpen = false
                                    onRename()
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Copy") },
                                onClick = {
                                    isMenuOpen = false
                                    onCopy()
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Move") },
                                onClick = {
                                    isMenuOpen = false
                                    onMove()
                                },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Outlined.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    isMenuOpen = false
                                    onDelete()
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
