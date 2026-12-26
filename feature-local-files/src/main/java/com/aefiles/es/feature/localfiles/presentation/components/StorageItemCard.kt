package com.aefiles.es.feature.localfiles.presentation.components

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aefiles.es.core.data.model.FileCategory
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.ui.theme.LocalAeGlassTokens
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StorageItemCard(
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

    val isArchiveFile = !item.isDirectory && item.extension.lowercase() in listOf(
        "zip", "tar", "gz", "tgz", "tar.gz", "7z", "rar", "bz2", "tbz2", "xz"
    )

    val isThumbnailSupported = !item.isDirectory && (
        item.category == FileCategory.IMAGE ||
        item.category == FileCategory.VIDEO ||
        item.category == FileCategory.APK ||
        item.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "mp4", "mkv", "avi", "mov", "webm", "apk")
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(if (isSelected) 1.5.dp else 0.9.dp, cardBorder, RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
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
            if (isMultiSelectMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (isSelected) "Selected" else "Not Selected",
                    tint = if (isSelected) {
                        if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onClick() }
                )
                Spacer(modifier = Modifier.width(10.dp))
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconContainerBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )

                if (isThumbnailSupported) {
                    var isImageLoaded by remember(item.path) { mutableStateOf(false) }
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(File(item.path))
                            .crossfade(true)
                            .build(),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        onSuccess = { isImageLoaded = true },
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .alpha(if (isImageLoaded) 1f else 0f)
                    )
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
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    val badge = item.badgeLabel
                    if (badge != null && !item.isDirectory) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(iconTint.copy(alpha = 0.15f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = iconTint
                            )
                        }
                    } else if (item.isDirectory && (item.childrenCount ?: 0) > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isDark) Color(0xFF0C4A6E) else Color(0xFFE0F2FE))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${item.childrenCount} items",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.padding(top = 2.dp))

                val sizeOrCount = if (item.isDirectory) {
                    val count = item.childrenCount ?: 0
                    if (count == 0) "0 items" else "$count items"
                } else {
                    item.formattedSize
                }

                Text(
                    text = "$sizeOrCount • ${formatShortDate(item.lastModified)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(
                    onClick = { isMenuOpen = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "More Options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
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

fun getItemVisualTokens(item: StorageItem, isDark: Boolean): Triple<ImageVector, Color, Color> {
    if (item.isDirectory) {
        return Triple(
            Icons.Outlined.Folder,
            if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
            if (isDark) Color(0xFF0C4A6E).copy(alpha = 0.6f) else Color(0xFFE0F2FE)
        )
    }

    return when (item.extension.lowercase()) {
        "tar.gz", "tgz", "gz", "tar", "zip", "7z", "rar", "bz2", "tbz2" -> Triple(
            Icons.Outlined.FolderZip,
            if (isDark) Color(0xFF34D399) else Color(0xFF059669),
            if (isDark) Color(0xFF064E3B).copy(alpha = 0.6f) else Color(0xFFD1FAE5)
        )
        "kt", "java", "py", "rs", "cpp", "c", "go", "js", "ts", "html", "css", "json", "xml", "sql" -> Triple(
            Icons.Outlined.Code,
            if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED),
            if (isDark) Color(0xFF3B1D66).copy(alpha = 0.6f) else Color(0xFFEDE9FE)
        )
        "kdbx", "key", "pem" -> Triple(
            Icons.Outlined.Key,
            if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
            if (isDark) Color(0xFF533104).copy(alpha = 0.6f) else Color(0xFFFEF3C7)
        )
        "sqlite", "db", "realm" -> Triple(
            Icons.Outlined.Storage,
            if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
            if (isDark) Color(0xFF0C4A6E).copy(alpha = 0.6f) else Color(0xFFE0F2FE)
        )
        "svg", "png", "jpg", "jpeg", "webp", "gif", "bmp", "heic" -> Triple(
            Icons.Outlined.PermMedia,
            if (isDark) Color(0xFFF472B6) else Color(0xFFDB2777),
            if (isDark) Color(0xFF500724).copy(alpha = 0.6f) else Color(0xFFFCE7F3)
        )
        else -> Triple(
            Icons.AutoMirrored.Outlined.InsertDriveFile,
            if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
            if (isDark) Color(0xFF1E293B).copy(alpha = 0.6f) else Color(0xFFF1F5F9)
        )
    }
}

fun formatShortDate(timestamp: Long): String {
    if (timestamp <= 0) return "Recent"
    val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
