package com.aefiles.es.tv.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.ui.components.AeGlassCard
import com.aefiles.es.core.ui.components.FileExtensionPill
import com.aefiles.es.core.ui.components.FileTypeClassifier
import com.aefiles.es.core.ui.components.TechBadge
import com.aefiles.es.core.ui.components.VideoPlayOverlay
import com.aefiles.es.core.ui.components.resolveFileVisualTokens
import com.aefiles.es.feature.localfiles.presentation.DialogState
import com.aefiles.es.feature.localfiles.presentation.LocalFilesViewModel
import com.aefiles.es.feature.localfiles.presentation.components.ApkIconLoader
import com.aefiles.es.feature.localfiles.presentation.components.CreateFolderDialog
import com.aefiles.es.feature.localfiles.presentation.components.DeleteConfirmDialog
import com.aefiles.es.feature.localfiles.presentation.components.FilePropertiesDialog
import com.aefiles.es.feature.localfiles.presentation.components.LocalFileCategoryFilter
import com.aefiles.es.feature.localfiles.presentation.components.RenameDialog
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TvLocalFilesScreen(
    onOpenFile: ((StorageItem) -> Unit)? = null,
    onOpenArchive: ((File) -> Unit)? = null,
    onPasteRemoteToLocal: ((String) -> Unit)? = null,
    viewModel: LocalFilesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var focusedItem by remember { mutableStateOf<StorageItem?>(null) }
    var hasAllFilesAccess by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()
                if (granted && !hasAllFilesAccess) {
                    viewModel.refresh()
                }
                hasAllFilesAccess = granted
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.filteredItems) {
        val current = focusedItem
        if (current == null || uiState.filteredItems.none { it.id == current.id }) {
            focusedItem = uiState.filteredItems.firstOrNull()
        }
    }

    val openItem: (StorageItem) -> Unit = { item ->
        when {
            item.isDirectory -> viewModel.loadDirectory(item.path)
            FileTypeClassifier.isArchive(item.extension, item.name) && onOpenArchive != null -> {
                onOpenArchive(File(item.path))
            }
            onOpenFile != null -> onOpenFile(item)
            else -> viewModel.showInspectDialog(item)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        // Left Column: Header, Category Chips, Universal Paste Bar, and File List
        Column(
            modifier = Modifier
                .weight(1.3f)
                .fillMaxHeight()
        ) {
            TvTopHeader(
                stats = uiState.storageStats,
                currentPath = uiState.currentPath,
                onNewFolder = viewModel::showCreateFolderDialog,
                onRefresh = viewModel::refresh
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (!hasAllFilesAccess) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF451A03),
                    border = BorderStroke(1.5.dp, Color(0xFFF59E0B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Grant All Files Access to view folders & media",
                            color = Color(0xFFFEF3C7),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        TvActionButton(
                            label = "Grant Access",
                            isPrimary = true,
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    val pkgIntent = Intent(
                                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    runCatching { context.startActivity(pkgIntent) }.onFailure {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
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

            // Universal Clipboard Paste Bar (Local <-> Network)
            val universalClip = uiState.universalClipboard
            if (universalClip != null || uiState.clipboard != null) {
                val isRemoteClip = universalClip?.hasRemoteEntries == true
                val summary = universalClip?.summaryText ?: uiState.clipboard?.let {
                    (if (it.isCut) "Move" else "Copy") + " ${it.items.size} item(s)"
                } ?: ""

                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0C4A6E),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = null,
                            tint = Color(0xFFBAE6FD),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TvActionButton(
                            label = "Paste Here",
                            isPrimary = true,
                            onClick = {
                                if (isRemoteClip) {
                                    onPasteRemoteToLocal?.invoke(uiState.currentPath)
                                } else {
                                    viewModel.pasteClipboard()
                                }
                            }
                        )
                        TvActionButton(
                            label = "Cancel",
                            isPrimary = false,
                            onClick = viewModel::clearClipboard
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(modifier = Modifier.weight(1f)) {
                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFF38BDF8))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (uiState.canNavigateUp) {
                            item(key = "navigate_up") {
                                TvNavigateUpCard(onClick = viewModel::navigateUp)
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
                                onClick = { openItem(item) }
                            )
                        }

                        if (uiState.filteredItems.isEmpty()) {
                            item(key = "empty_tv") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = uiState.errorMessage ?: "Folder is empty",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(20.dp))

        // Right Column: Live Visual Thumbnail Preview & File Actions Inspector
        Box(
            modifier = Modifier
                .weight(0.9f)
                .fillMaxHeight()
        ) {
            TvFilePreviewInspector(
                item = focusedItem ?: uiState.filteredItems.firstOrNull(),
                onOpen = openItem,
                onCopy = { item -> viewModel.copySelected(listOf(item)) },
                onCut = { item -> viewModel.cutSelected(listOf(item)) },
                onRename = { item -> viewModel.showRenameDialog(item) },
                onDelete = { item -> viewModel.showDeleteDialog(listOf(item)) },
                onProperties = { item -> viewModel.showInspectDialog(item) }
            )
        }
    }

    when (val dialog = uiState.dialogState) {
        is DialogState.CreateFolder -> {
            CreateFolderDialog(
                onDismiss = viewModel::dismissDialog,
                onConfirm = viewModel::createFolder
            )
        }
        is DialogState.Rename -> {
            RenameDialog(
                item = dialog.item,
                onDismiss = viewModel::dismissDialog,
                onConfirm = { newName -> viewModel.renameItem(dialog.item, newName) }
            )
        }
        is DialogState.DeleteConfirm -> {
            DeleteConfirmDialog(
                items = dialog.items,
                onDismiss = viewModel::dismissDialog,
                onConfirm = { viewModel.deleteConfirmed(dialog.items) }
            )
        }
        is DialogState.Inspect -> {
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
    currentPath: String,
    onNewFolder: () -> Unit,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0C4A6E)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tv,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "AEFILES TV",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.5.sp
                        ),
                        color = Color(0xFF38BDF8)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${stats.formattedFree} Free (${stats.usedPercentage}% used)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        color = Color(0xFF94A3B8)
                    )
                }
                Text(
                    text = currentPath.ifBlank { "/storage/emulated/0" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TvIconChip(icon = Icons.Outlined.CreateNewFolder, contentDescription = "New Folder", onClick = onNewFolder)
            TvIconChip(icon = Icons.Outlined.Refresh, contentDescription = "Refresh", onClick = onRefresh)
        }
    }
}

@Composable
private fun TvIconChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.08f else 1.0f, label = "iconChipScale")

    Box(
        modifier = Modifier
            .scale(scale)
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isFocused) Color(0xFF0284C7) else Color(0xFF1E293B))
            .border(
                if (isFocused) 2.5.dp else 1.dp,
                if (isFocused) Color(0xFF7DD3FC) else Color(0xFF334155),
                RoundedCornerShape(10.dp)
            )
            .onFocusChanged { isFocused = it.hasFocus }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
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
    val scale by animateFloatAsState(if (isFocused) 1.06f else 1.0f, label = "chipScale")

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
                if (isFocused) 2.5.dp else 1.dp,
                if (isFocused) Color(0xFF7DD3FC) else Color(0xFF334155),
                RoundedCornerShape(20.dp)
            )
            .onFocusChanged { isFocused = it.hasFocus }
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = filter.icon,
                contentDescription = null,
                tint = if (isFocused || isSelected) Color.White else Color(0xFF94A3B8),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = filter.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isFocused || isSelected) Color.White else Color(0xFF94A3B8)
            )
            if (count != null && count > 0) {
                Spacer(modifier = Modifier.width(5.dp))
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
private fun TvNavigateUpCard(onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.02f else 1.0f, label = "navUpScale")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .onFocusChanged { isFocused = it.hasFocus }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isFocused) Color(0xFF0C4A6E) else Color(0xFF1E293B).copy(alpha = 0.7f),
        border = BorderStroke(
            if (isFocused) 2.5.dp else 1.dp,
            if (isFocused) Color(0xFF7DD3FC) else Color(0xFF334155)
        )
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
    onClick: () -> Unit
) {
    var hasLocalFocus by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (hasLocalFocus) 1.02f else 1.0f, label = "cardScale")
    val tokens = resolveFileVisualTokens(
        isDirectory = item.isDirectory,
        extension = item.extension,
        isDark = true,
        name = item.name
    )
    val isVideo = FileTypeClassifier.isVideo(item.extension, item.name)
    val isApk = !item.isDirectory && item.extension.equals("apk", ignoreCase = true)
    val isThumbSupported = FileTypeClassifier.supportsLocalThumbnail(item.isDirectory, item.extension, item.name)
    val badge = item.badgeLabel ?: FileTypeClassifier.badgeLabel(item.isDirectory, item.extension, item.name)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .onFocusChanged {
                hasLocalFocus = it.hasFocus
                if (it.hasFocus) onFocus()
            }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = when {
            hasLocalFocus -> Color(0xFF0284C7).copy(alpha = 0.42f)
            isFocused -> Color(0xFF1E293B)
            else -> Color(0xFF131D2A).copy(alpha = 0.85f)
        },
        border = BorderStroke(
            if (hasLocalFocus) 3.dp else 1.dp,
            if (hasLocalFocus) Color(0xFF7DD3FC) else Color(0xFF1E2F45)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tokens.containerBackground),
                contentAlignment = Alignment.Center
            ) {
                val context = LocalContext.current
                Icon(
                    imageVector = tokens.icon,
                    contentDescription = null,
                    tint = tokens.tint,
                    modifier = Modifier.size(21.dp)
                )
                if (isApk) {
                    var apkBmp by remember(item.path) { mutableStateOf<Bitmap?>(ApkIconLoader.getCached(item.path)) }
                    LaunchedEffect(item.path) {
                        if (apkBmp == null) apkBmp = ApkIconLoader.loadIcon(context, item.path)
                    }
                    apkBmp?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                } else if (isThumbSupported) {
                    var loaded by remember(item.path) { mutableStateOf(false) }
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(File(item.path))
                            .size(160)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        onSuccess = { loaded = true },
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (loaded) 1f else 0f)
                    )
                    if (isVideo && loaded) {
                        VideoPlayOverlay(size = 18.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (badge != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        FileExtensionPill(label = badge, accentColor = tokens.tint)
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                val sizeText = if (item.isDirectory) {
                    val count = item.childrenCount ?: 0
                    "$count items"
                } else {
                    item.formattedSize
                }
                Text(
                    text = "$sizeText • ${formatTvDate(item.lastModified)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}

@Composable
private fun TvFilePreviewInspector(
    item: StorageItem?,
    onOpen: (StorageItem) -> Unit,
    onCopy: (StorageItem) -> Unit,
    onCut: (StorageItem) -> Unit,
    onRename: (StorageItem) -> Unit,
    onDelete: (StorageItem) -> Unit,
    onProperties: (StorageItem) -> Unit
) {
    AeGlassCard(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(20.dp)
    ) {
        if (item == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Select an item to preview details",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8)
                )
            }
        } else {
            val context = LocalContext.current
            val tokens = resolveFileVisualTokens(
                isDirectory = item.isDirectory,
                extension = item.extension,
                isDark = true,
                name = item.name
            )
            val isVideo = FileTypeClassifier.isVideo(item.extension, item.name)
            val isApk = !item.isDirectory && item.extension.equals("apk", ignoreCase = true)
            val isThumbSupported = FileTypeClassifier.supportsLocalThumbnail(item.isDirectory, item.extension, item.name)

            Column(modifier = Modifier.fillMaxSize()) {
                // Visual Preview Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.containerBackground.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tokens.icon,
                        contentDescription = null,
                        tint = tokens.tint,
                        modifier = Modifier.size(56.dp)
                    )
                    if (isApk) {
                        var apkBmp by remember(item.path) { mutableStateOf<Bitmap?>(ApkIconLoader.getCached(item.path)) }
                        LaunchedEffect(item.path) {
                            if (apkBmp == null) apkBmp = ApkIconLoader.loadIcon(context, item.path)
                        }
                        apkBmp?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = item.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(20.dp))
                            )
                        }
                    } else if (isThumbSupported) {
                        var loaded by remember(item.path) { mutableStateOf(false) }
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(File(item.path))
                                .size(640)
                                .crossfade(true)
                                .build(),
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            onSuccess = { loaded = true },
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (loaded) 1f else 0f)
                        )
                        if (isVideo && loaded) {
                            VideoPlayOverlay(size = 44.dp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color(0xFF334155))
                Spacer(modifier = Modifier.height(10.dp))

                TvDetailRow("Type", if (item.isDirectory) "Folder" else item.category.name)
                TvDetailRow("Size", if (item.isDirectory) "${item.childrenCount ?: 0} items" else item.formattedSize)
                TvDetailRow("Modified", formatTvDate(item.lastModified))
                TvDetailRow("Path", item.path)

                Spacer(modifier = Modifier.weight(1f))

                // D-pad Action Buttons (Row 1 + Row 2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvActionButton(label = "Open", isPrimary = true, onClick = { onOpen(item) })
                    TvActionButton(label = "Copy", isPrimary = false, onClick = { onCopy(item) })
                    TvActionButton(label = "Cut", isPrimary = false, onClick = { onCut(item) })
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvActionButton(label = "Rename", isPrimary = false, onClick = { onRename(item) })
                    TvActionButton(label = "Info", isPrimary = false, onClick = { onProperties(item) })
                    TvActionButton(label = "Delete", isPrimary = false, isDanger = true, onClick = { onDelete(item) })
                }
            }
        }
    }
}

@Composable
private fun TvActionButton(
    label: String,
    isPrimary: Boolean,
    isDanger: Boolean = false,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.05f else 1.0f, label = "btnScale")

    Box(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    isFocused && isDanger -> Color(0xFFDC2626)
                    isFocused -> Color(0xFF0284C7)
                    isDanger -> Color(0xFF450A0A)
                    isPrimary -> Color(0xFF0C4A6E)
                    else -> Color(0xFF1E293B)
                }
            )
            .border(
                if (isFocused) 2.5.dp else 1.dp,
                when {
                    isFocused && isDanger -> Color(0xFFFCA5A5)
                    isFocused -> Color(0xFF7DD3FC)
                    isDanger -> Color(0xFF7F1D1D)
                    else -> Color(0xFF334155)
                },
                RoundedCornerShape(10.dp)
            )
            .onFocusChanged { isFocused = it.hasFocus }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp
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
        Spacer(modifier = Modifier.width(12.dp))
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

private fun formatTvDate(timestamp: Long): String {
    if (timestamp <= 0L) return "Recent"
    return SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(timestamp))
}
