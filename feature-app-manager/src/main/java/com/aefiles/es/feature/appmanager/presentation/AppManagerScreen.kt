package com.aefiles.es.feature.appmanager.presentation

import com.aefiles.es.core.ui.theme.LocalAeGlassTokens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aefiles.es.core.ui.components.TechBadge
import com.aefiles.es.feature.appmanager.domain.model.AppFilter
import com.aefiles.es.feature.appmanager.domain.model.AppInfoItem
import com.aefiles.es.feature.appmanager.domain.model.AppSortOrder
import com.aefiles.es.feature.mediaviewer.data.util.FileOpenerHelper
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppManagerScreen(
    onBack: () -> Unit,
    viewModel: AppManagerViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDark = LocalAeGlassTokens.current.isDark
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showSortMenu by remember { mutableStateOf(false) }
    var splitWarningApp by remember { mutableStateOf<AppInfoItem?>(null) }
    var splitWarningIsShare by remember { mutableStateOf(false) }

    BackHandler(enabled = uiState.isSearching || uiState.isMultiSelectMode) {
        when {
            uiState.isSearching -> viewModel.closeSearch()
            uiState.isMultiSelectMode -> viewModel.clearSelection()
        }
    }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    Scaffold(
        topBar = {
            when {
                uiState.isSearching -> {
                    SearchAppTopBar(
                        query = uiState.searchQuery,
                        onQueryChange = viewModel::onSearchQueryChanged,
                        onClose = viewModel::closeSearch,
                        isDark = isDark
                    )
                }
                uiState.isMultiSelectMode -> {
                    TopAppBar(
                        title = {
                            Text(
                                text = "${uiState.selectedPackages.size} selected",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = viewModel::clearSelection) {
                                Icon(Icons.Outlined.Close, contentDescription = "Exit selection")
                            }
                        },
                        actions = {
                            IconButton(onClick = viewModel::selectAll) {
                                Icon(Icons.Outlined.SelectAll, contentDescription = "Select all apps")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = if (isDark) Color(0xFF0A1118) else Color(0xFFF8FAFC)
                        )
                    )
                }
                else -> {
                    TopAppBar(
                        title = {
                            Text(
                                text = "Installed Apps Manager",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            IconButton(onClick = viewModel::toggleMultiSelectMode) {
                                Icon(Icons.Outlined.SelectAll, contentDescription = "Select apps for backup")
                            }
                            IconButton(onClick = viewModel::openSearch) {
                                Icon(Icons.Outlined.Search, contentDescription = "Search apps")
                            }
                            Box {
                                IconButton(onClick = { showSortMenu = true }) {
                                    Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Sort apps")
                                }
                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false }
                                ) {
                                    AppSortOrder.entries.forEach { sort ->
                                        DropdownMenuItem(
                                            text = { Text(sort.label) },
                                            onClick = {
                                                viewModel.setSortOrder(sort)
                                                showSortMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = if (isDark) Color(0xFF0A1118) else Color(0xFFF8FAFC)
                        )
                    )
                }
            }
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Stats Summary Pill Card
                item(key = "app_stats_pill") {
                    AppManagerStatsPill(
                        userApps = uiState.userAppsCount,
                        systemApps = uiState.systemAppsCount,
                        isDark = isDark
                    )
                }

                // 2. Filter Chips Bar
                item(key = "filter_chips") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AppFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = uiState.currentFilter == filter,
                                onClick = { viewModel.setFilter(filter) },
                                label = { Text(filter.label) },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (isDark) Color(0xFF0284C7) else Color(0xFFE0F2FE),
                                    selectedLabelColor = if (isDark) Color.White else Color(0xFF0284C7)
                                )
                            )
                        }
                    }
                }

                // 3. Apps List
                items(
                    items = uiState.filteredApps,
                    key = { it.packageName }
                ) { appItem ->
                    val isSelected = uiState.selectedPackages.contains(appItem.packageName)
                    AppItemCard(
                        item = appItem,
                        isSelected = isSelected,
                        isMultiSelectMode = uiState.isMultiSelectMode,
                        onToggleSelect = { viewModel.toggleSelection(appItem.packageName) },
                        onExportApk = {
                            if (appItem.isSplitApp) {
                                splitWarningApp = appItem
                                splitWarningIsShare = false
                            } else {
                                viewModel.exportSingleApk(appItem)
                            }
                        },
                        onShareApk = {
                            if (appItem.isSplitApp) {
                                splitWarningApp = appItem
                                splitWarningIsShare = true
                            } else {
                                viewModel.prepareShareFile(appItem) { file ->
                                    FileOpenerHelper.shareFile(context, file)
                                }
                            }
                        },
                        onLaunch = { viewModel.launchApp(appItem.packageName) },
                        onAppDetails = { viewModel.openAppDetails(appItem.packageName) },
                        onUninstall = {
                            val intent = Intent(Intent.ACTION_DELETE).apply {
                                data = Uri.parse("package:" + appItem.packageName)
                            }
                            context.startActivity(intent)
                        },
                        isDark = isDark
                    )
                }
            }

            // Batch Action Floating Bar
            AnimatedVisibility(
                visible = uiState.isMultiSelectMode && uiState.selectedPackages.isNotEmpty(),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp, start = 16.dp, end = 16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isDark) Color(0xFF0F172A) else Color(0xFFFFFFFF),
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = viewModel::clearSelection) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear")
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "" + uiState.selectedPackages.size + " apps selected",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Button(
                            onClick = viewModel::exportSelectedApks,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) Color(0xFF0284C7) else Color(0xFF134E5E)
                            )
                        ) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Backup APKs", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                    )
                }
            }

            val warningApp = splitWarningApp
            if (warningApp != null) {
                AlertDialog(
                    onDismissRequest = { splitWarningApp = null },
                    title = {
                        Text(
                            text = "Split APK App",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    text = {
                        Text(
                            text = "${warningApp.appName} is a split app (${warningApp.splitSourceDirs.size + 1} APK parts). A standalone .apk won't install on another phone.\n\nAE Files can ${if (splitWarningIsShare) "share" else "export"} all parts together as ${warningApp.sanitizedExportFileName}, which can be installed on compatible devices using a split-APK installer (e.g. SAI or APKMirror Installer).",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val target = warningApp
                                val isShare = splitWarningIsShare
                                splitWarningApp = null
                                if (isShare) {
                                    viewModel.prepareShareFile(target) { file ->
                                        FileOpenerHelper.shareFile(context, file)
                                    }
                                } else {
                                    viewModel.exportSingleApk(target)
                                }
                            }
                        ) {
                            Text(if (splitWarningIsShare) "Share .apks" else "Export .apks")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { splitWarningApp = null }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            val exportProgress = uiState.exportProgress
            if (exportProgress != null && !exportProgress.isCompleted) {
                val fraction = if (exportProgress.totalCount > 0) {
                    (exportProgress.processedCount.toFloat() / exportProgress.totalCount).coerceIn(0f, 1f)
                } else {
                    0f
                }
                AlertDialog(
                    onDismissRequest = {},
                    title = {
                        Text(
                            text = "Backing up APKs",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = exportProgress.currentAppName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "${exportProgress.processedCount} / ${exportProgress.totalCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    confirmButton = {}
                )
            }
        }
    }
}

@Composable
private fun AppManagerStatsPill(
    userApps: Int,
    systemApps: Int,
    isDark: Boolean
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) Color(0xFF131D2A) else Color(0xFFF1F5F9),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "" + userApps,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                    )
                )
                Text(
                    text = "User Apps",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(24.dp)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "" + systemApps,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color(0xFFA7F3D0) else Color(0xFF059669)
                    )
                )
                Text(
                    text = "System Apps",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(24.dp)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "" + (userApps + systemApps),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Total Packages",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppItemCard(
    item: AppInfoItem,
    isSelected: Boolean,
    isMultiSelectMode: Boolean,
    onToggleSelect: () -> Unit,
    onExportApk: () -> Unit,
    onShareApk: () -> Unit,
    onLaunch: () -> Unit,
    onAppDetails: () -> Unit,
    onUninstall: () -> Unit,
    isDark: Boolean
) {
    var isMenuOpen by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = {
                    if (isMultiSelectMode) onToggleSelect() else onLaunch()
                },
                onLongClick = onToggleSelect
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                if (isDark) Color(0xFF0C4A6E).copy(alpha = 0.4f) else Color(0xFFE0F2FE).copy(alpha = 0.7f)
            } else {
                if (isDark) Color(0xFF131D2A) else Color(0xFFFFFFFF)
            }
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (isSelected) {
                if (isDark) Color(0xFF0284C7) else Color(0xFF38BDF8)
            } else {
                if (isDark) Color(0xFF1E2F45) else Color(0xFFE2ECF2)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMultiSelectMode) {
                IconButton(onClick = onToggleSelect, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isSelected) {
                            if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            // App Icon
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)),
                contentAlignment = Alignment.Center
            ) {
                if (item.icon != null) {
                    val bitmap = remember(item.packageName) {
                        try {
                            item.icon.toBitmap(96, 96).asImageBitmap()
                        } catch (e: Exception) {
                            null
                        }
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = item.appName,
                            modifier = Modifier.size(36.dp)
                        )
                    } else {
                        Icon(Icons.Outlined.Android, contentDescription = null, tint = Color(0xFF10B981))
                    }
                } else {
                    Icon(Icons.Outlined.Android, contentDescription = null, tint = Color(0xFF10B981))
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.appName,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    TechBadge(
                        text = "v" + item.versionName,
                        backgroundColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.isSplitApp) {
                        Spacer(modifier = Modifier.width(6.dp))
                        TechBadge(
                            text = "SPLIT",
                            backgroundColor = if (isDark) Color(0xFF78350F).copy(alpha = 0.5f) else Color(0xFFFEF3C7),
                            contentColor = if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = item.packageName,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.formattedSize,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "• Installed: " + item.formattedInstallDate,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    )
                }
            }

            // Context Menu Button
            Box {
                IconButton(onClick = { isMenuOpen = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Options")
                }
                DropdownMenu(
                    expanded = isMenuOpen,
                    onDismissRequest = { isMenuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(if (item.isSplitApp) "Backup Bundle (.apks)" else "Backup / Export APK") },
                        onClick = {
                            isMenuOpen = false
                            onExportApk()
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (item.isSplitApp) "Share Bundle (.apks)" else "Share APK") },
                        onClick = {
                            isMenuOpen = false
                            onShareApk()
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Launch App") },
                        onClick = {
                            isMenuOpen = false
                            onLaunch()
                        },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("App Info") },
                        onClick = {
                            isMenuOpen = false
                            onAppDetails()
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    )
                    if (!item.isSystemApp) {
                        DropdownMenuItem(
                            text = { Text("Uninstall", color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                isMenuOpen = false
                                onUninstall()
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchAppTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    isDark: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text("Search apps by name or package...", fontSize = 13.sp) },
            leadingIcon = {
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = "Search",
                    tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = if (isDark) Color(0xFF131D2A) else Color(0xFFF1F5F9),
                unfocusedContainerColor = if (isDark) Color(0xFF131D2A) else Color(0xFFF1F5F9),
                focusedBorderColor = if (isDark) Color(0xFF0284C7) else Color(0xFF38BDF8),
                unfocusedBorderColor = if (isDark) Color(0xFF1E2F45) else Color(0xFFE2ECF2)
            )
        )

        Spacer(modifier = Modifier.width(8.dp))

        IconButton(onClick = onClose) {
            Icon(Icons.Outlined.Close, contentDescription = "Close search")
        }
    }
}
