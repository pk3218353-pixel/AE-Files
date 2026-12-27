package com.aefiles.es.feature.localfiles.presentation

import com.aefiles.es.core.data.clipboard.UniversalClipboardState
import com.aefiles.es.core.data.model.FileOperationProgress
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.data.model.StorageStats
import com.aefiles.es.core.data.repository.BookmarkItem
import com.aefiles.es.core.data.repository.TrashItem
import com.aefiles.es.feature.localfiles.data.usb.UsbDriveInfo
import com.aefiles.es.feature.localfiles.data.usb.UsbFileEntry
import com.aefiles.es.feature.localfiles.presentation.components.FileSortOrder
import com.aefiles.es.feature.localfiles.presentation.components.FileViewMode
import com.aefiles.es.feature.localfiles.presentation.components.LocalFileCategoryFilter
import java.util.UUID

data class FolderTab(
    val id: String = UUID.randomUUID().toString(),
    val path: String
) {
    val label: String
        get() = path.trimEnd('/').substringAfterLast('/').ifBlank { "Storage" }
}

data class ClipboardState(
    val items: List<StorageItem>,
    val isCut: Boolean
)

sealed interface DialogState {
    data object CreateFolder : DialogState
    data class Rename(val item: StorageItem) : DialogState
    data class DeleteConfirm(val items: List<StorageItem>) : DialogState
    data class Inspect(val item: StorageItem) : DialogState
    data object StoragePermissionRequest : DialogState
}

data class LocalFilesUiState(
    val isLoading: Boolean = false,
    val currentPath: String = "",
    val items: List<StorageItem> = emptyList(),
    val rootItems: List<StorageItem> = emptyList(),
    val storageStats: StorageStats = StorageStats(),
    val errorMessage: String? = null,
    val selectedFilter: LocalFileCategoryFilter = LocalFileCategoryFilter.ALL,
    val sortOrder: FileSortOrder = FileSortOrder.DATE_DESC,
    val viewMode: FileViewMode = FileViewMode.LIST,
    val showHiddenFiles: Boolean = false,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val isDeepSearchActive: Boolean = false,
    val deepSearchResults: List<StorageItem>? = null,
    val selectedItemIds: Set<String> = emptySet(),
    val isMultiSelectMode: Boolean = false,
    val selectedForPreview: StorageItem? = null,
    val clipboard: ClipboardState? = null,
    val universalClipboard: UniversalClipboardState? = null,
    val operationProgress: FileOperationProgress = FileOperationProgress.Idle,
    val dialogState: DialogState? = null,
    val userMessage: String? = null,
    val hasStoragePermission: Boolean = true,
    val isDarkTheme: Boolean = false,
    val watchPath: String = "/storage/emulated/0/",
    val watchErrors: Int = 0,
    val bookmarks: List<BookmarkItem> = emptyList(),
    val showBookmarksSheet: Boolean = false,
    val trashItems: List<TrashItem> = emptyList(),
    val showTrashSheet: Boolean = false,
    val showUsbSheet: Boolean = false,
    val usbDrives: List<UsbDriveInfo> = emptyList(),
    val activeUsbDrive: UsbDriveInfo? = null,
    val usbCurrentPath: String = "/",
    val usbEntries: List<UsbFileEntry> = emptyList(),
    val isUsbLoading: Boolean = false,
    val usbStatusMessage: String? = null,
    val tabs: List<FolderTab> = listOf(FolderTab(id = "default", path = "/storage/emulated/0")),
    val activeTabId: String = "default"
) {
    val isCurrentPathBookmarked: Boolean
        get() {
            val normalized = currentPath.trimEnd('/')
            return normalized.isNotBlank() && bookmarks.any { it.path.trimEnd('/') == normalized }
        }

    val canNavigateUp: Boolean
        get() {
            if (currentPath.isBlank() || currentPath == "root") return false
            val currentNormalized = currentPath.trimEnd('/')
            val defaultRoot = rootItems.firstOrNull()?.path?.trimEnd('/') ?: "/storage/emulated/0"
            if (currentNormalized == defaultRoot || currentNormalized == "/storage/emulated/0" || currentNormalized == "/sdcard") {
                return false
            }
            if (rootItems.any { it.path.trimEnd('/') == currentNormalized }) {
                return false
            }
            val parent = java.io.File(currentPath).parentFile ?: return false
            return parent.exists() && parent.canRead()
        }

    val selectedItems: List<StorageItem>
        get() = items.filter { it.id in selectedItemIds }

    val isAllSelected: Boolean
        get() = items.isNotEmpty() && selectedItemIds.size == items.size

    val filteredItems: List<StorageItem>
        get() {
            val baseList = if (isDeepSearchActive && deepSearchResults != null) {
                deepSearchResults
            } else {
                items
            }
            var result = if (showHiddenFiles) {
                baseList
            } else {
                baseList.filter { !it.name.startsWith(".") && !it.name.startsWith("._") }
            }
            if (selectedFilter != LocalFileCategoryFilter.ALL) {
                result = result.filter { selectedFilter.matches(it) }
            }
            if (searchQuery.isNotBlank() && !isDeepSearchActive) {
                result = result.filter { it.name.contains(searchQuery, ignoreCase = true) }
            }

            return when (sortOrder) {
                FileSortOrder.NAME_ASC -> result.sortedWith(compareByDescending<StorageItem> { it.isDirectory }.thenBy { it.name.lowercase() })
                FileSortOrder.NAME_DESC -> result.sortedWith(compareByDescending<StorageItem> { it.isDirectory }.thenByDescending { it.name.lowercase() })
                FileSortOrder.DATE_DESC -> result.sortedWith(compareByDescending<StorageItem> { it.isDirectory }.thenByDescending { it.lastModified })
                FileSortOrder.DATE_ASC -> result.sortedWith(compareByDescending<StorageItem> { it.isDirectory }.thenBy { it.lastModified })
                FileSortOrder.SIZE_DESC -> result.sortedWith(compareByDescending<StorageItem> { it.isDirectory }.thenByDescending { it.size })
                FileSortOrder.SIZE_ASC -> result.sortedWith(compareByDescending<StorageItem> { it.isDirectory }.thenBy { it.size })
            }
        }

    val directories: List<StorageItem>
        get() = filteredItems.filter { it.isDirectory }

    val payloadFiles: List<StorageItem>
        get() = filteredItems.filter { !it.isDirectory }

    val totalPayloadBytes: Long
        get() = payloadFiles.sumOf { it.size }

    val formattedTotalPayloadBytes: String
        get() {
            if (totalPayloadBytes <= 0) return "TOTAL: 0 B"
            val gb = totalPayloadBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
            return if (gb >= 0.1) {
                String.format(java.util.Locale.US, "TOTAL: %.2f GB", gb)
            } else {
                val mb = totalPayloadBytes.toDouble() / (1024.0 * 1024.0)
                String.format(java.util.Locale.US, "TOTAL: %.1f MB", mb)
            }
        }

    val pathSegments: List<Pair<String, String>>
        get() {
            if (currentPath.isBlank() || currentPath.startsWith("content://")) {
                return listOf("storage" to currentPath)
            }
            val parts = currentPath.split("/").filter { it.isNotBlank() }
            val segments = mutableListOf<Pair<String, String>>()
            var accumulated = ""
            for (part in parts) {
                accumulated += "/$part"
                segments.add(part to accumulated)
            }
            return if (segments.isEmpty()) listOf("storage" to "") else segments
        }
}
