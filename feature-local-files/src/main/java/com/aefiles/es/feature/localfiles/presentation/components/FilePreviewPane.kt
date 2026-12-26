package com.aefiles.es.feature.localfiles.presentation.components

import com.aefiles.es.core.ui.theme.LocalAeGlassTokens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.ui.components.AeGlassCard
import com.aefiles.es.core.ui.components.TechBadge
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FilePreviewPane(
    item: StorageItem?,
    onOpen: (StorageItem) -> Unit,
    onCopy: (StorageItem) -> Unit,
    onMove: (StorageItem) -> Unit,
    onRename: (StorageItem) -> Unit,
    onDelete: (StorageItem) -> Unit,
    onOpenWith: (StorageItem) -> Unit = {},
    onShare: (StorageItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalAeGlassTokens.current.isDark
    val scrollState = rememberScrollState()

    AeGlassCard(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(24.dp),
        elevation = 0.dp
    ) {
        if (item == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isDark) Color(0xFF131D2A) else Color(0xFFE2ECF2)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Folder,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No File Selected",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Select any file or folder to view specifications and actions",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val (icon, iconTint, iconBg) = getPreviewVisualTokens(item, isDark)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(20.dp)
            ) {
                // Header Row: Big Icon + Name + Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val badge = item.badgeLabel
                            if (badge != null) {
                                TechBadge(
                                    text = badge,
                                    backgroundColor = if (isDark) Color(0xFF16384C) else Color(0xFFE0F2FE),
                                    contentColor = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }

                            if (item.hashBadge != null) {
                                TechBadge(
                                    text = item.hashBadge!!,
                                    backgroundColor = if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5),
                                    contentColor = if (isDark) Color(0xFF6EE7B7) else Color(0xFF065F46)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.height(16.dp))

                // Action Buttons: Row 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onOpen(item) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDark) Color(0xFF0284C7) else Color(0xFF134E5E)
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }

                    if (!item.isDirectory) {
                        OutlinedButton(
                            onClick = { onOpenWith(item) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Open with", fontSize = 13.sp, maxLines = 1, softWrap = false)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onCopy(item) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy", fontSize = 13.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Action Buttons: Row 2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!item.isDirectory) {
                        OutlinedButton(
                            onClick = { onShare(item) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                        }
                    }

                    OutlinedButton(
                        onClick = { onCopy(item) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }

                    OutlinedButton(
                        onClick = { onMove(item) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Move", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }

                    OutlinedButton(
                        onClick = { onRename(item) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Rename", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }

                    OutlinedButton(
                        onClick = { onDelete(item) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "SPECIFICATIONS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                val dateStr = if (item.lastModified > 0) sdf.format(Date(item.lastModified)) else "Unknown"

                DetailRow("Type", if (item.isDirectory) "Directory / Folder" else item.category.name)
                DetailRow("Size", item.formattedSize)
                DetailRow("Permissions", if (item.permissions.isNotBlank()) item.permissions else "drwxr-xr-x")
                DetailRow("Modified", dateStr)
                DetailRow("Path", item.path)

                Spacer(modifier = Modifier.height(18.dp))

                // Mock Content / Digest Preview Box
                Text(
                    text = "CONTENT PREVIEW",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                        .border(1.dp, if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = when {
                            item.isDirectory -> "Directory: ${item.name}\nChildren: ${item.size} items\nAccess: Readable/Writable\nMount: /dev/block/bootdevice/by-name/userdata"
                            item.extension.lowercase() in listOf("kt", "java", "py", "c", "patch") -> "// Source code snippet\npackage com.aefiles.es\n\nfun verifyIntegrity(): Boolean {\n    return sha256Checksum.isVerified()\n}"
                            item.extension.lowercase() in listOf("tar.gz", "zip", "7z") -> "[Archive Index]\n./manifest.json (1.2 KB)\n./bin/payload.elf (4.8 MB)\n./assets/keys.bin (256 B)"
                            else -> "Binary payload (${item.formattedSize})\nSHA-256: 7f4a9b2c3d4e5f6a1b2c3d4e5f\nEncryption: Ae AES-256-GCM"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(90.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun getPreviewVisualTokens(item: StorageItem, isDark: Boolean): Triple<ImageVector, Color, Color> {
    if (item.isDirectory) {
        return Triple(
            Icons.Outlined.Folder,
            if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
            if (isDark) Color(0xFF0C4A6E) else Color(0xFFE0F2FE)
        )
    }
    return when (item.extension.lowercase()) {
        "tar.gz", "tgz", "gz", "tar", "zip", "7z", "rar" -> Triple(
            Icons.Outlined.FolderZip,
            if (isDark) Color(0xFF34D399) else Color(0xFF059669),
            if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5)
        )
        "patch", "diff", "kt", "java", "py", "rs", "cpp", "c", "go", "js", "ts" -> Triple(
            Icons.Outlined.Code,
            if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED),
            if (isDark) Color(0xFF3B1D66) else Color(0xFFEDE9FE)
        )
        "kdbx", "key", "pem" -> Triple(
            Icons.Outlined.Key,
            if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
            if (isDark) Color(0xFF533104) else Color(0xFFFEF3C7)
        )
        "sqlite", "db", "realm" -> Triple(
            Icons.Outlined.Storage,
            if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
            if (isDark) Color(0xFF0C4A6E) else Color(0xFFE0F2FE)
        )
        "svg", "png", "jpg", "jpeg", "webp" -> Triple(
            Icons.Outlined.PermMedia,
            if (isDark) Color(0xFFF472B6) else Color(0xFFDB2777),
            if (isDark) Color(0xFF500724) else Color(0xFFFCE7F3)
        )
        else -> Triple(
            Icons.AutoMirrored.Outlined.InsertDriveFile,
            if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
            if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
        )
    }
}
