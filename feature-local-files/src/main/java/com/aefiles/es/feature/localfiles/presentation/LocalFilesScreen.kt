package com.aefiles.es.feature.localfiles.presentation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.aefiles.es.core.data.model.FileOperationProgress
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.ui.components.AeTopAppBar
import com.aefiles.es.feature.localfiles.presentation.components.BatchActionBar
import com.aefiles.es.feature.localfiles.presentation.components.BookmarksSheet
import com.aefiles.es.feature.localfiles.presentation.components.BreadcrumbBar
import com.aefiles.es.feature.localfiles.presentation.components.TrashSheet
import com.aefiles.es.feature.localfiles.presentation.components.UsbOtgSheet
import com.aefiles.es.feature.localfiles.presentation.components.CategoryChipsBar
import com.aefiles.es.feature.localfiles.presentation.components.CreateFolderDialog
import com.aefiles.es.feature.localfiles.presentation.components.DeleteConfirmDialog
import com.aefiles.es.feature.localfiles.presentation.components.FilePropertiesDialog
import com.aefiles.es.feature.localfiles.presentation.components.FileViewMode
import com.aefiles.es.feature.localfiles.presentation.components.LocalFileCategoryFilter
import com.aefiles.es.feature.localfiles.presentation.components.OperationProgressDialog
import com.aefiles.es.feature.localfiles.presentation.components.PasteActionBar
import com.aefiles.es.feature.localfiles.presentation.components.RenameDialog
import com.aefiles.es.feature.localfiles.presentation.components.SectionHeader
import com.aefiles.es.feature.localfiles.presentation.components.SortAndControlBar
import com.aefiles.es.feature.localfiles.presentation.components.StorageCompactItemCard
import com.aefiles.es.feature.localfiles.presentation.components.StorageGridItemCard
import com.aefiles.es.feature.localfiles.presentation.components.StorageItemCard
import com.aefiles.es.feature.localfiles.presentation.components.StorageOverviewCard
import java.io.File

@Composable
fun LocalFilesScreen(
    onOpenFile: (StorageItem) -> Unit,
    onOpenArchive: ((File) -> Unit)? = null,
    onStorageAnalyzerClick: (() -> Unit)? = null,
    onAppManagerClick: (() -> Unit)? = null,
    onDoubleBackExit: (() -> Unit)? = null,
    onPasteRemoteToLocal: ((destPath: String) -> Unit)? = null,
    viewModel: LocalFilesViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    var isTopMenuOpen by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        when {
            uiState.isSearchActive -> {
                viewModel.setSearchActive(false)
            }
            uiState.isMultiSelectMode -> {
                viewModel.clearSelection()
            }
            uiState.selectedForPreview != null -> {
                viewModel.closePreview()
            }
            uiState.dialogState != null -> {
                viewModel.dismissDialog()
            }
            uiState.canNavigateUp -> {
                viewModel.navigateUp()
            }
            else -> {
                onDoubleBackExit?.invoke()
            }
        }
    }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    val isArchiveFile: (StorageItem) -> Boolean = { item ->
        val ext = item.extension.lowercase()
        ext in listOf("zip", "tar", "gz", "tgz", "7z", "rar", "bz2", "xz")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AeTopAppBar(
                title = "Local Storage",
                eyebrow = "AEFILES",
                onNavigateUp = if (uiState.canNavigateUp) {
                    { viewModel.navigateUp() }
                } else null,
                onSearchClick = { viewModel.setSearchActive(!uiState.isSearchActive) },
                onToggleTheme = { viewModel.toggleTheme() },
                onStorageAnalyzerClick = onStorageAnalyzerClick,
                onAppManagerClick = onAppManagerClick,
                onMoreClick = { isTopMenuOpen = true }
            )

            Box(modifier = Modifier.align(Alignment.End).padding(end = 16.dp)) {
                DropdownMenu(
                    expanded = isTopMenuOpen,
                    onDismissRequest = { isTopMenuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("New Folder") },
                        onClick = {
                            isTopMenuOpen = false
                            viewModel.showCreateFolderDialog()
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.CreateNewFolder, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Refresh") },
                        onClick = {
                            isTopMenuOpen = false
                            viewModel.refresh()
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.Refresh, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (uiState.isCurrentPathBookmarked) "Unpin Folder" else "Bookmark Folder") },
                        onClick = {
                            isTopMenuOpen = false
                            viewModel.toggleCurrentFolderBookmark()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (uiState.isCurrentPathBookmarked) Icons.Outlined.BookmarkRemove else Icons.Outlined.BookmarkAdd,
                                contentDescription = null
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Bookmarks") },
                        onClick = {
                            isTopMenuOpen = false
                            viewModel.openBookmarksSheet()
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.Bookmark, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Recycle Bin") },
                        onClick = {
                            isTopMenuOpen = false
                            viewModel.openTrashSheet()
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("USB OTG Drives") },
                        onClick = {
                            isTopMenuOpen = false
                            viewModel.openUsbSheet()
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.Usb, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(if (uiState.showHiddenFiles) "Hide Hidden Files" else "Show Hidden Files")
                        },
                        onClick = {
                            isTopMenuOpen = false
                            viewModel.toggleShowHiddenFiles()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (uiState.showHiddenFiles) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = null
                            )
                        }
                    )
                    if (onAppManagerClick != null) {
                        DropdownMenuItem(
                            text = { Text("App Manager") },
                            onClick = {
                                isTopMenuOpen = false
                                onAppManagerClick()
                            }
                        )
                    }
                    if (onStorageAnalyzerClick != null) {
                        DropdownMenuItem(
                            text = { Text("Storage Analyzer") },
                            onClick = {
                                isTopMenuOpen = false
                                onStorageAnalyzerClick()
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.isSearchActive,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        placeholder = { Text("Search files & folders...", fontSize = 14.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotBlank()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            BreadcrumbBar(
                segments = uiState.pathSegments,
                onSegmentClick = { path -> viewModel.loadDirectory(path) },
                modifier = Modifier.fillMaxWidth()
            )

            // Compact multi-tab strip (shown when 2+ tabs open, with '+' button always accessible in menu/bar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                uiState.tabs.forEach { tab ->
                    val isActive = tab.id == uiState.activeTabId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { viewModel.switchTab(tab.id) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, end = if (uiState.tabs.size > 1) 4.dp else 10.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (uiState.tabs.size > 1) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close tab",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable { viewModel.closeTab(tab.id) }
                                )
                            }
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.addTab() }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "New tab",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            CategoryChipsBar(
                selectedFilter = uiState.selectedFilter,
                totalCount = uiState.items.size,
                onFilterSelected = viewModel::setFilter,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (uiState.isLoading && uiState.items.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else if (uiState.errorMessage != null && uiState.items.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = uiState.errorMessage ?: "Cannot access directory",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        TextButton(onClick = viewModel::refresh) {
                            Text("Retry")
                        }
                    }
                } else {
                    when (uiState.viewMode) {
                        FileViewMode.LIST -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 6.dp,
                                    bottom = 120.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (uiState.currentPath == "/storage/emulated/0" || uiState.currentPath.isBlank()) {
                                    item(key = "storage_overview") {
                                        StorageOverviewCard(
                                            stats = uiState.storageStats,
                                            onClick = onStorageAnalyzerClick,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 8.dp)
                                        )
                                    }
                                }

                                item(key = "sort_and_controls") {
                                    SortAndControlBar(
                                        sortOrder = uiState.sortOrder,
                                        viewMode = uiState.viewMode,
                                        isMultiSelectMode = uiState.isMultiSelectMode,
                                        onSortChange = viewModel::setSortOrder,
                                        onViewModeChange = viewModel::setViewMode,
                                        onToggleMultiSelect = viewModel::toggleMultiSelectMode,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                if (uiState.directories.isNotEmpty() && uiState.selectedFilter == LocalFileCategoryFilter.ALL) {
                                    item(key = "section_directories") {
                                        SectionHeader(
                                            title = "DIRECTORIES",
                                            count = uiState.directories.size,
                                            subtitle = uiState.sortOrder.label
                                        )
                                    }

                                    items(items = uiState.directories, key = { it.id }) { item ->
                                        StorageItemCard(
                                            item = item,
                                            isSelected = item.id in uiState.selectedItemIds,
                                            isMultiSelectMode = uiState.isMultiSelectMode,
                                            onClick = {
                                                if (uiState.isMultiSelectMode) {
                                                    viewModel.toggleItemSelection(item)
                                                } else {
                                                    viewModel.loadDirectory(item.path)
                                                }
                                            },
                                            onLongClick = { viewModel.toggleItemSelection(item) },
                                            onRename = { viewModel.showRenameDialog(item) },
                                            onDelete = { viewModel.showDeleteDialog(listOf(item)) },
                                            onCopy = { viewModel.copySelected(listOf(item)) },
                                            onMove = { viewModel.cutSelected(listOf(item)) },
                                            onInfo = { viewModel.showInspectDialog(item) },
                                            onOpenWith = { openExternal(context, item) },
                                            onShare = { shareFile(context, item) }
                                        )
                                    }
                                }

                                if (uiState.payloadFiles.isNotEmpty()) {
                                    item(key = "section_files") {
                                        SectionHeader(
                                            title = "FILES",
                                            count = uiState.payloadFiles.size,
                                            subtitle = uiState.formattedTotalPayloadBytes
                                        )
                                    }

                                    items(items = uiState.payloadFiles, key = { it.id }) { item ->
                                        StorageItemCard(
                                            item = item,
                                            isSelected = item.id in uiState.selectedItemIds,
                                            isMultiSelectMode = uiState.isMultiSelectMode,
                                            onClick = {
                                                if (uiState.isMultiSelectMode) {
                                                    viewModel.toggleItemSelection(item)
                                                } else if (isArchiveFile(item) && onOpenArchive != null) {
                                                    onOpenArchive(File(item.path))
                                                } else {
                                                    onOpenFile(item)
                                                }
                                            },
                                            onLongClick = { viewModel.toggleItemSelection(item) },
                                            onRename = { viewModel.showRenameDialog(item) },
                                            onDelete = { viewModel.showDeleteDialog(listOf(item)) },
                                            onCopy = { viewModel.copySelected(listOf(item)) },
                                            onMove = { viewModel.cutSelected(listOf(item)) },
                                            onInfo = { viewModel.showInspectDialog(item) },
                                            onOpenWith = { openExternal(context, item) },
                                            onShare = { shareFile(context, item) },
                                            onExtract = if (isArchiveFile(item) && onOpenArchive != null) {
                                                { onOpenArchive(File(item.path)) }
                                            } else null
                                        )
                                    }
                                }

                                if (uiState.filteredItems.isEmpty() && !uiState.isLoading) {
                                    item(key = "empty_state") {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 40.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.FolderOff,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "No files found",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        FileViewMode.GRID -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 105.dp),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 6.dp,
                                    bottom = 120.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (uiState.currentPath == "/storage/emulated/0" || uiState.currentPath.isBlank()) {
                                    item(key = "storage_overview_grid", span = { GridItemSpan(maxLineSpan) }) {
                                        StorageOverviewCard(
                                            stats = uiState.storageStats,
                                            onClick = onStorageAnalyzerClick,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 8.dp)
                                        )
                                    }
                                }

                                item(key = "sort_and_controls_grid", span = { GridItemSpan(maxLineSpan) }) {
                                    SortAndControlBar(
                                        sortOrder = uiState.sortOrder,
                                        viewMode = uiState.viewMode,
                                        isMultiSelectMode = uiState.isMultiSelectMode,
                                        onSortChange = viewModel::setSortOrder,
                                        onViewModeChange = viewModel::setViewMode,
                                        onToggleMultiSelect = viewModel::toggleMultiSelectMode,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                if (uiState.directories.isNotEmpty() && uiState.selectedFilter == LocalFileCategoryFilter.ALL) {
                                    item(key = "section_directories_grid", span = { GridItemSpan(maxLineSpan) }) {
                                        SectionHeader(
                                            title = "DIRECTORIES",
                                            count = uiState.directories.size,
                                            subtitle = uiState.sortOrder.label
                                        )
                                    }

                                    items(items = uiState.directories, key = { it.id }) { item ->
                                        StorageGridItemCard(
                                            item = item,
                                            isSelected = item.id in uiState.selectedItemIds,
                                            isMultiSelectMode = uiState.isMultiSelectMode,
                                            onClick = {
                                                if (uiState.isMultiSelectMode) {
                                                    viewModel.toggleItemSelection(item)
                                                } else {
                                                    viewModel.loadDirectory(item.path)
                                                }
                                            },
                                            onLongClick = { viewModel.toggleItemSelection(item) },
                                            onRename = { viewModel.showRenameDialog(item) },
                                            onDelete = { viewModel.showDeleteDialog(listOf(item)) },
                                            onCopy = { viewModel.copySelected(listOf(item)) },
                                            onMove = { viewModel.cutSelected(listOf(item)) },
                                            onInfo = { viewModel.showInspectDialog(item) },
                                            onOpenWith = { openExternal(context, item) },
                                            onShare = { shareFile(context, item) }
                                        )
                                    }
                                }

                                if (uiState.payloadFiles.isNotEmpty()) {
                                    item(key = "section_files_grid", span = { GridItemSpan(maxLineSpan) }) {
                                        SectionHeader(
                                            title = "FILES",
                                            count = uiState.payloadFiles.size,
                                            subtitle = uiState.formattedTotalPayloadBytes
                                        )
                                    }

                                    items(items = uiState.payloadFiles, key = { it.id }) { item ->
                                        StorageGridItemCard(
                                            item = item,
                                            isSelected = item.id in uiState.selectedItemIds,
                                            isMultiSelectMode = uiState.isMultiSelectMode,
                                            onClick = {
                                                if (uiState.isMultiSelectMode) {
                                                    viewModel.toggleItemSelection(item)
                                                } else if (isArchiveFile(item) && onOpenArchive != null) {
                                                    onOpenArchive(File(item.path))
                                                } else {
                                                    onOpenFile(item)
                                                }
                                            },
                                            onLongClick = { viewModel.toggleItemSelection(item) },
                                            onRename = { viewModel.showRenameDialog(item) },
                                            onDelete = { viewModel.showDeleteDialog(listOf(item)) },
                                            onCopy = { viewModel.copySelected(listOf(item)) },
                                            onMove = { viewModel.cutSelected(listOf(item)) },
                                            onInfo = { viewModel.showInspectDialog(item) },
                                            onOpenWith = { openExternal(context, item) },
                                            onShare = { shareFile(context, item) },
                                            onExtract = if (isArchiveFile(item) && onOpenArchive != null) {
                                                { onOpenArchive(File(item.path)) }
                                            } else null
                                        )
                                    }
                                }

                                if (uiState.filteredItems.isEmpty() && !uiState.isLoading) {
                                    item(key = "empty_state_grid", span = { GridItemSpan(maxLineSpan) }) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 40.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.FolderOff,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "No files found",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        FileViewMode.COMPACT -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 6.dp,
                                    bottom = 120.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (uiState.currentPath == "/storage/emulated/0" || uiState.currentPath.isBlank()) {
                                    item(key = "storage_overview_compact") {
                                        StorageOverviewCard(
                                            stats = uiState.storageStats,
                                            onClick = onStorageAnalyzerClick,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 8.dp)
                                        )
                                    }
                                }

                                item(key = "sort_and_controls_compact") {
                                    SortAndControlBar(
                                        sortOrder = uiState.sortOrder,
                                        viewMode = uiState.viewMode,
                                        isMultiSelectMode = uiState.isMultiSelectMode,
                                        onSortChange = viewModel::setSortOrder,
                                        onViewModeChange = viewModel::setViewMode,
                                        onToggleMultiSelect = viewModel::toggleMultiSelectMode,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                if (uiState.directories.isNotEmpty() && uiState.selectedFilter == LocalFileCategoryFilter.ALL) {
                                    item(key = "section_directories_compact") {
                                        SectionHeader(
                                            title = "DIRECTORIES",
                                            count = uiState.directories.size,
                                            subtitle = uiState.sortOrder.label
                                        )
                                    }

                                    items(items = uiState.directories, key = { it.id }) { item ->
                                        StorageCompactItemCard(
                                            item = item,
                                            isSelected = item.id in uiState.selectedItemIds,
                                            isMultiSelectMode = uiState.isMultiSelectMode,
                                            onClick = {
                                                if (uiState.isMultiSelectMode) {
                                                    viewModel.toggleItemSelection(item)
                                                } else {
                                                    viewModel.loadDirectory(item.path)
                                                }
                                            },
                                            onLongClick = { viewModel.toggleItemSelection(item) },
                                            onRename = { viewModel.showRenameDialog(item) },
                                            onDelete = { viewModel.showDeleteDialog(listOf(item)) },
                                            onCopy = { viewModel.copySelected(listOf(item)) },
                                            onMove = { viewModel.cutSelected(listOf(item)) },
                                            onInfo = { viewModel.showInspectDialog(item) },
                                            onOpenWith = { openExternal(context, item) },
                                            onShare = { shareFile(context, item) }
                                        )
                                    }
                                }

                                if (uiState.payloadFiles.isNotEmpty()) {
                                    item(key = "section_files_compact") {
                                        SectionHeader(
                                            title = "FILES",
                                            count = uiState.payloadFiles.size,
                                            subtitle = uiState.formattedTotalPayloadBytes
                                        )
                                    }

                                    items(items = uiState.payloadFiles, key = { it.id }) { item ->
                                        StorageCompactItemCard(
                                            item = item,
                                            isSelected = item.id in uiState.selectedItemIds,
                                            isMultiSelectMode = uiState.isMultiSelectMode,
                                            onClick = {
                                                if (uiState.isMultiSelectMode) {
                                                    viewModel.toggleItemSelection(item)
                                                } else if (isArchiveFile(item) && onOpenArchive != null) {
                                                    onOpenArchive(File(item.path))
                                                } else {
                                                    onOpenFile(item)
                                                }
                                            },
                                            onLongClick = { viewModel.toggleItemSelection(item) },
                                            onRename = { viewModel.showRenameDialog(item) },
                                            onDelete = { viewModel.showDeleteDialog(listOf(item)) },
                                            onCopy = { viewModel.copySelected(listOf(item)) },
                                            onMove = { viewModel.cutSelected(listOf(item)) },
                                            onInfo = { viewModel.showInspectDialog(item) },
                                            onOpenWith = { openExternal(context, item) },
                                            onShare = { shareFile(context, item) },
                                            onExtract = if (isArchiveFile(item) && onOpenArchive != null) {
                                                { onOpenArchive(File(item.path)) }
                                            } else null
                                        )
                                    }
                                }

                                if (uiState.filteredItems.isEmpty() && !uiState.isLoading) {
                                    item(key = "empty_state_compact") {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 40.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.FolderOff,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "No files found",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Action Button with proper bottom navigation clearance
                FloatingActionButton(
                    onClick = { viewModel.showCreateFolderDialog() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 20.dp, bottom = 92.dp)
                        .size(54.dp)
                        .shadow(8.dp, CircleShape, spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Create Folder",
                        modifier = Modifier.size(24.dp)
                    )
                }

                if (uiState.isMultiSelectMode) {
                    BatchActionBar(
                        selectedCount = uiState.selectedItemIds.size,
                        isAllSelected = uiState.isAllSelected,
                        onToggleSelectAll = {
                            if (uiState.isAllSelected) viewModel.clearSelection() else viewModel.selectAll()
                        },
                        onCopy = { viewModel.copySelected(uiState.selectedItems) },
                        onCut = { viewModel.cutSelected(uiState.selectedItems) },
                        onDelete = { viewModel.showDeleteDialog(uiState.selectedItems) },
                        onClose = { viewModel.clearSelection() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
                    )
                }

                val universalClip = uiState.universalClipboard
                if ((universalClip != null || uiState.clipboard != null) && !uiState.isMultiSelectMode) {
                    val isRemoteClip = universalClip?.hasRemoteEntries == true
                    val summary = universalClip?.summaryText ?: uiState.clipboard?.let {
                        (if (it.isCut) "Moving" else "Copying") + " ${it.items.size} item(s)"
                    } ?: ""
                    PasteActionBar(
                        summaryText = summary,
                        onPaste = {
                            if (isRemoteClip) {
                                onPasteRemoteToLocal?.invoke(uiState.currentPath)
                            } else {
                                viewModel.pasteClipboard()
                            }
                        },
                        onCancel = { viewModel.clearClipboard() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 90.dp)
                )
            }
        }

        when (val dialog = uiState.dialogState) {
            is DialogState.CreateFolder -> {
                CreateFolderDialog(
                    onConfirm = { name -> viewModel.createFolder(name) },
                    onDismiss = { viewModel.dismissDialog() }
                )
            }
            is DialogState.Rename -> {
                RenameDialog(
                    item = dialog.item,
                    onConfirm = { newName -> viewModel.renameItem(dialog.item, newName) },
                    onDismiss = { viewModel.dismissDialog() }
                )
            }
            is DialogState.DeleteConfirm -> {
                val canMoveToTrash = dialog.items.isNotEmpty() && dialog.items.all { !it.isSaf }
                DeleteConfirmDialog(
                    items = dialog.items,
                    onConfirm = { viewModel.deleteConfirmed(dialog.items) },
                    onDismiss = { viewModel.dismissDialog() },
                    allowMoveToTrash = canMoveToTrash,
                    onConfirmWithTrashOption = { moveToTrash ->
                        viewModel.deleteConfirmed(dialog.items, moveToTrash = moveToTrash)
                    }
                )
            }
            is DialogState.Inspect -> {
                FilePropertiesDialog(
                    item = dialog.item,
                    onDismiss = { viewModel.dismissDialog() }
                )
            }
            null -> Unit
            else -> Unit
        }

        (uiState.operationProgress as? FileOperationProgress.InProgress)?.let { inProgress ->
            OperationProgressDialog(
                progress = inProgress,
                onCancel = { viewModel.cancelOperation() }
            )
        }

        if (uiState.showBookmarksSheet) {
            BookmarksSheet(
                bookmarks = uiState.bookmarks,
                onOpenBookmark = { bookmark ->
                    viewModel.dismissBookmarksSheet()
                    viewModel.loadDirectory(bookmark.path)
                },
                onRemoveBookmark = viewModel::removeBookmark,
                onDismiss = viewModel::dismissBookmarksSheet
            )
        }

        if (uiState.showTrashSheet) {
            TrashSheet(
                items = uiState.trashItems,
                onRestore = viewModel::restoreTrashItem,
                onDeletePermanently = viewModel::deleteTrashPermanently,
                onEmptyTrash = viewModel::emptyTrash,
                onDismiss = viewModel::dismissTrashSheet
            )
        }

        if (uiState.showUsbSheet) {
            UsbOtgSheet(
                drives = uiState.usbDrives,
                activeDrive = uiState.activeUsbDrive,
                currentPath = uiState.usbCurrentPath,
                entries = uiState.usbEntries,
                isLoading = uiState.isUsbLoading,
                statusMessage = uiState.usbStatusMessage,
                onRefreshDrives = viewModel::refreshUsbDrives,
                onSelectDrive = viewModel::selectUsbDrive,
                onOpenEntry = viewModel::openUsbEntry,
                onNavigateUp = viewModel::navigateUsbUp,
                onCopyToDownloads = viewModel::copyUsbEntryToDownloads,
                onDeleteEntry = viewModel::deleteUsbEntry,
                onDismiss = viewModel::dismissUsbSheet
            )
        }
    }
}

private fun openExternal(context: android.content.Context, item: StorageItem) {
    try {
        val file = File(item.path)
        val uri: Uri = FileProvider.getUriForFile(
            context,
            context.packageName + ".fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, item.mimeType ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Open with"))
    } catch (e: Exception) {
        Toast.makeText(context, "Cannot open file: " + e.message, Toast.LENGTH_SHORT).show()
    }
}

private fun shareFile(context: android.content.Context, item: StorageItem) {
    try {
        val file = File(item.path)
        val uri: Uri = FileProvider.getUriForFile(
            context,
            context.packageName + ".fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType ?: "*/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share file"))
    } catch (e: Exception) {
        Toast.makeText(context, "Cannot share file: " + e.message, Toast.LENGTH_SHORT).show()
    }
}
