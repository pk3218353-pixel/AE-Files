package com.aefiles.es.tv.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.ui.components.AeGlassCard
import com.aefiles.es.core.ui.components.TechBadge
import com.aefiles.es.feature.localfiles.presentation.LocalFilesViewModel
import com.aefiles.es.feature.localfiles.presentation.components.CreateFolderDialog
import com.aefiles.es.feature.localfiles.presentation.components.DeleteConfirmDialog
import com.aefiles.es.feature.localfiles.presentation.components.FilePropertiesDialog
import com.aefiles.es.feature.localfiles.presentation.components.LocalFileCategoryFilter
import com.aefiles.es.feature.localfiles.presentation.components.RenameDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TvLocalFilesScreen(
    onOpenFile: ((StorageItem) -> Unit)? = null,
    viewModel: LocalFilesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var focusedItem by remember { mutableStateOf<StorageItem?>(null) }
    val initialFocusRequester = remember { FocusRequester() }

    LaunchedEffect(uiState.items) {
        if (focusedItem == null && uiState.items.isNotEmpty()) {
            focusedItem = uiState.items.first()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        // Left Column (60%): Header, Category Row, and List with D-pad navigation
        Column(
            modifier = Modifier
                .weight(1.3f)
                .fillMaxHeight()
        ) {
            // TV Header Bar
            TvTopHeader(
                stats = uiState.storageStats,
                currentPath = uiState.currentPath
            )

            Spacer(modifier = Modifier.height(14.dp))

            // TV Category Filter Chips Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(LocalFileCategoryFilter.entries) { filter ->
                    TvCategoryChip(
                        filter = filter,
                        isSelected = filter == uiState.selectedFilter,
                        count = if (filter == LocalFileCategoryFilter.ALL) uiState.items.size else null,
                        onClick = { viewModel.setFilter(filter) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // TV File List with Focus Scale & Key Handling
            Box(modifier = Modifier.weight(1f)) {
                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFF38BDF8))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (uiState.currentPath.isNotBlank() && uiState.currentPath != "root") {
                            item(key = "navigate_up") {
                                TvNavigateUpCard(
                                    onClick = { viewModel.navigateUp() }
                                )
                            }
                        }

                        items(
                            items = uiState.filteredItems,
                            key = { it.id }
                        ) { item ->
                            TvStorageItemCard(
                                item = item,
                                isFocused = focusedItem?.id == item.id,
                                onFocus = { focusedItem = item },
                                onClick = {
                                    when {
                                        item.isDirectory -> viewModel.loadDirectory(item.path)
                                        onOpenFile != null -> onOpenFile(item)
                                        else -> viewModel.showInspectDialog(item)
                                    }
                                },
                                onLongClick = { viewModel.showInspectDialog(item) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(20.dp))

        // Right Column (40%): Live File Preview & Details Inspector
        Box(
            modifier = Modifier
                .weight(0.9f)
                .fillMaxHeight()
        ) {
            TvFilePreviewInspector(
                item = focusedItem ?: uiState.filteredItems.firstOrNull(),
                onOpen = { item ->
                    when {
                        item.isDirectory -> viewModel.loadDirectory(item.path)
                        onOpenFile != null -> onOpenFile(item)
                        else -> viewModel.showInspectDialog(item)
                    }
                },
                onRename = { item -> viewModel.showRenameDialog(item) },
                onDelete = { item -> viewModel.showDeleteDialog(listOf(item)) }
            )
        }
    }

    // Dialogs
    when (val dialog = uiState.dialogState) {
        is com.aefiles.es.feature.localfiles.presentation.DialogState.CreateFolder -> {
            CreateFolderDialog(
                onDismiss = viewModel::dismissDialog,
                onConfirm = viewModel::createFolder
            )
        }
        is com.aefiles.es.feature.localfiles.presentation.DialogState.Rename -> {
            RenameDialog(
                item = dialog.item,
                onDismiss = viewModel::dismissDialog,
                onConfirm = { newName -> viewModel.renameItem(dialog.item, newName) }
            )
        }
        is com.aefiles.es.feature.localfiles.presentation.DialogState.DeleteConfirm -> {
            DeleteConfirmDialog(
                items = dialog.items,
                onDismiss = viewModel::dismissDialog,
                onConfirm = { viewModel.deleteConfirmed(dialog.items) }
            )
        }
        is com.aefiles.es.feature.localfiles.presentation.DialogState.Inspect -> {
            FilePropertiesDialog(
                item = dialog.item,
                onDismiss = viewModel::dismissDialog
            )
        }
        else -> Unit
    }
}

@Composable
private fun TvTopHeader(
    stats: com.aefiles.es.core.data.model.StorageStats,
    currentPath: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0C4A6E)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tv,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "AEFILES TV",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.5.sp
                        ),
                        color = Color(0xFF38BDF8)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TechBadge(
                        text = stats.storageTechnology,
                        backgroundColor = Color(0xFF164E63),
                        contentColor = Color(0xFF67E8F9)
                    )
                }
                Text(
                    text = if (currentPath.isNotBlank()) currentPath else "/storage/emulated/0/",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Free Capacity Callout
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${stats.formattedFree} Free",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 16.sp
                ),
                color = Color(0xFF38BDF8)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "(${stats.usedPercentage}% used)",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = Color(0xFF94A3B8)
            )
        }
    }
}

@Composable
private fun TvCategoryChip(
    filter: LocalFileCategoryFilter,
    isSelected: Boolean,
    count: Int?,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.08f else 1.0f, label = "chipScale")

    Box(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(20.dp))
            .background(
                when {
                    isFocused -> Color(0xFF0284C7)
                    isSelected -> Color(0xFF0F766E)
                    else -> Color(0xFF1E293B)
                }
            )
            .border(
                1.5.dp,
                if (isFocused) Color(0xFF38BDF8) else Color(0xFF334155),
                RoundedCornerShape(20.dp)
            )
            .focusable()
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = filter.icon,
                contentDescription = null,
                tint = if (isFocused || isSelected) Color.White else Color(0xFF94A3B8),
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = filter.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isFocused || isSelected) Color.White else Color(0xFF94A3B8)
            )
            if (count != null && count > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "($count)",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun TvNavigateUpCard(
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.03f else 1.0f, label = "navUpScale")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .focusable()
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isFocused) Color(0xFF0C4A6E) else Color(0xFF1E293B).copy(alpha = 0.7f),
        border = BorderStroke(1.5.dp, if (isFocused) Color(0xFF38BDF8) else Color(0xFF334155))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Folder,
                contentDescription = null,
                tint = Color(0xFF38BDF8),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = ".. (Parent Directory)",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                ),
                color = Color.White
            )
        }
    }
}

@Composable
private fun TvStorageItemCard(
    item: StorageItem,
    isFocused: Boolean,
    onFocus: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    var hasLocalFocus by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (hasLocalFocus) 1.04f else 1.0f, label = "cardScale")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .focusable()
            .onFocusChanged {
                hasLocalFocus = it.isFocused
                if (it.isFocused) onFocus()
            }
            .onKeyEvent { keyEvent ->
                if (keyEvent.key == Key.DirectionCenter || keyEvent.key == Key.Enter) {
                    onClick()
                    true
                } else false
            }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = when {
            hasLocalFocus -> Color(0xFF0C4A6E)
            isFocused -> Color(0xFF1E293B)
            else -> Color(0xFF131D2A).copy(alpha = 0.8f)
        },
        border = BorderStroke(
            if (hasLocalFocus) 2.dp else 1.dp,
            if (hasLocalFocus) Color(0xFF38BDF8) else Color(0xFF1E2F45)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (item.isDirectory) Color(0xFF0C4A6E) else Color(0xFF1E293B)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.isDirectory) Icons.Outlined.Folder else Icons.Outlined.Description,
                    contentDescription = null,
                    tint = if (item.isDirectory) Color(0xFF38BDF8) else Color(0xFFA78BFA),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    val badge = item.badgeLabel
                    if (badge != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        TechBadge(
                            text = badge,
                            backgroundColor = Color(0xFF16384C),
                            contentColor = Color(0xFF7DD3FC)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "${item.formattedSize} • ${item.permissions}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = Color(0xFF94A3B8)
                )
            }

            if (item.hashBadge != null) {
                TechBadge(
                    text = item.hashBadge!!,
                    backgroundColor = Color(0xFF064E3B),
                    contentColor = Color(0xFF6EE7B7)
                )
            }
        }
    }
}

@Composable
private fun TvFilePreviewInspector(
    item: StorageItem?,
    onOpen: (StorageItem) -> Unit,
    onRename: (StorageItem) -> Unit,
    onDelete: (StorageItem) -> Unit
) {
    AeGlassCard(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(20.dp)
    ) {
        if (item == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Navigate items to inspect details",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0C4A6E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (item.isDirectory) Icons.Outlined.Folder else Icons.Outlined.Description,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.badgeLabel != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            TechBadge(text = item.badgeLabel!!, backgroundColor = Color(0xFF16384C), contentColor = Color(0xFF7DD3FC))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color(0xFF334155))
                Spacer(modifier = Modifier.height(12.dp))

                // Detail Specs
                TvDetailRow("Size", item.formattedSize)
                TvDetailRow("Permissions", item.permissions)
                if (item.hashBadge != null) {
                    TvDetailRow("Checksum", item.hashBadge!!)
                }
                TvDetailRow("Path", item.path)

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "PREVIEW",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    ),
                    color = Color(0xFF94A3B8)
                )
                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF090D14))
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (item.isDirectory) {
                            "Directory Container\nItems: ${item.childrenCount ?: 0}\nPress [SELECT] to enter"
                        } else {
                            "File Type: ${item.category.name}\nSize: ${item.formattedSize}\nPermissions: ${item.permissions}\nStatus: Read/Write Access Available"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        ),
                        color = Color(0xFF94A3B8)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TvActionButton(label = "Open [Enter]", isPrimary = true, onClick = { onOpen(item) })
                    TvActionButton(label = "Rename", isPrimary = false, onClick = { onRename(item) })
                }
            }
        }
    }
}

@Composable
private fun TvActionButton(
    label: String,
    isPrimary: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.06f else 1.0f, label = "btnScale")

    Box(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    isFocused -> Color(0xFF0284C7)
                    isPrimary -> Color(0xFF0C4A6E)
                    else -> Color(0xFF1E293B)
                }
            )
            .border(1.dp, if (isFocused) Color(0xFF38BDF8) else Color(0xFF334155), RoundedCornerShape(12.dp))
            .focusable()
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            ),
            color = Color.White
        )
    }
}

@Composable
private fun TvDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = Color(0xFF94A3B8)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
