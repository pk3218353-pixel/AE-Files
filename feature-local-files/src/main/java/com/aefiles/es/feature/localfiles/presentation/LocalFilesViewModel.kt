package com.aefiles.es.feature.localfiles.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aefiles.es.core.data.clipboard.ClipboardEntry
import com.aefiles.es.core.data.clipboard.UniversalClipboard
import com.aefiles.es.core.data.model.FileOperationProgress
import com.aefiles.es.core.data.model.Resource
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.data.preferences.AppThemeMode
import com.aefiles.es.core.data.preferences.UserPreferencesRepository
import com.aefiles.es.core.data.repository.BookmarkItem
import com.aefiles.es.core.data.repository.BookmarksRepository
import com.aefiles.es.core.data.repository.TrashItem
import com.aefiles.es.core.data.repository.TrashManager
import com.aefiles.es.feature.localfiles.data.usb.UsbDriveInfo
import com.aefiles.es.feature.localfiles.data.usb.UsbFileEntry
import com.aefiles.es.feature.localfiles.data.usb.UsbOtgManager
import com.aefiles.es.feature.localfiles.domain.CopyFilesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import com.aefiles.es.feature.localfiles.domain.CreateFolderUseCase
import com.aefiles.es.feature.localfiles.domain.DeleteFilesUseCase
import com.aefiles.es.feature.localfiles.domain.GetLocalFilesUseCase
import com.aefiles.es.feature.localfiles.domain.GetStorageStatsUseCase
import com.aefiles.es.feature.localfiles.domain.MoveFilesUseCase
import com.aefiles.es.feature.localfiles.domain.RenameFileUseCase
import com.aefiles.es.feature.localfiles.domain.SearchFilesUseCase
import com.aefiles.es.feature.localfiles.presentation.components.FileSortOrder
import com.aefiles.es.feature.localfiles.presentation.components.FileViewMode
import com.aefiles.es.feature.localfiles.presentation.components.LocalFileCategoryFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LocalFilesViewModel @Inject constructor(
    private val getLocalFilesUseCase: GetLocalFilesUseCase,
    private val createFolderUseCase: CreateFolderUseCase,
    private val renameFileUseCase: RenameFileUseCase,
    private val deleteFilesUseCase: DeleteFilesUseCase,
    private val copyFilesUseCase: CopyFilesUseCase,
    private val moveFilesUseCase: MoveFilesUseCase,
    private val searchFilesUseCase: SearchFilesUseCase,
    private val getStorageStatsUseCase: GetStorageStatsUseCase,
    private val preferencesRepository: UserPreferencesRepository,
    private val bookmarksRepository: BookmarksRepository,
    private val trashManager: TrashManager,
    private val usbOtgManager: UsbOtgManager,
    private val universalClipboard: UniversalClipboard
) : ViewModel() {

    private val _uiState = MutableStateFlow(LocalFilesUiState())
    val uiState: StateFlow<LocalFilesUiState> = _uiState.asStateFlow()

    private var operationJob: Job? = null

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                val viewMode = try { FileViewMode.valueOf(prefs.defaultViewMode) } catch (e: Exception) { FileViewMode.LIST }
                val sortOrder = try { FileSortOrder.valueOf(prefs.defaultSortOrder) } catch (e: Exception) { FileSortOrder.DATE_DESC }
                _uiState.update {
                    it.copy(
                        viewMode = viewMode,
                        sortOrder = sortOrder,
                        showHiddenFiles = prefs.showHiddenFiles
                    )
                }
            }
        }
        viewModelScope.launch {
            bookmarksRepository.bookmarks.collect { list ->
                _uiState.update { it.copy(bookmarks = list) }
            }
        }
        viewModelScope.launch {
            universalClipboard.state.collect { clip ->
                _uiState.update { state ->
                    state.copy(
                        universalClipboard = clip,
                        clipboard = if (clip == null || clip.hasRemoteEntries) null else state.clipboard
                    )
                }
            }
        }
        loadDirectory("/storage/emulated/0")
        loadStats()
    }

    fun toggleCurrentFolderBookmark() {
        val current = _uiState.value.currentPath
        if (current.isBlank()) return
        val label = current.trimEnd('/').substringAfterLast('/').ifBlank { "Storage" }
        val added = bookmarksRepository.toggleBookmark(current, label, isDirectory = true)
        _uiState.update {
            it.copy(userMessage = if (added) "Bookmarked '$label'" else "Removed bookmark '$label'")
        }
    }

    fun removeBookmark(item: BookmarkItem) {
        bookmarksRepository.removeBookmark(item.path)
        _uiState.update { it.copy(userMessage = "Removed bookmark '${item.label}'") }
    }

    fun openBookmarksSheet() {
        _uiState.update { it.copy(showBookmarksSheet = true) }
    }

    fun dismissBookmarksSheet() {
        _uiState.update { it.copy(showBookmarksSheet = false) }
    }

    fun openTrashSheet() {
        _uiState.update { it.copy(showTrashSheet = true) }
        refreshTrash()
    }

    fun dismissTrashSheet() {
        _uiState.update { it.copy(showTrashSheet = false) }
    }

    fun refreshTrash() {
        viewModelScope.launch {
            val entries = withContext(Dispatchers.IO) { trashManager.listTrash() }
            _uiState.update { it.copy(trashItems = entries) }
        }
    }

    fun restoreTrashItem(item: TrashItem) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { trashManager.restore(item) }
            if (result.isSuccess) {
                val restoredFile = result.getOrNull()
                _uiState.update { it.copy(userMessage = "Restored '${restoredFile?.name ?: item.originalName}'") }
                refreshTrash()
                loadDirectory(_uiState.value.currentPath)
            } else {
                _uiState.update { it.copy(userMessage = "Restore failed: ${result.exceptionOrNull()?.message}") }
            }
        }
    }

    fun deleteTrashPermanently(item: TrashItem) {
        viewModelScope.launch {
            val deleted = withContext(Dispatchers.IO) { trashManager.deletePermanently(item) }
            _uiState.update {
                it.copy(userMessage = if (deleted) "Deleted '${item.originalName}' permanently" else "Failed to delete '${item.originalName}'")
            }
            refreshTrash()
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) { trashManager.emptyTrash() }
            _uiState.update { it.copy(userMessage = "Emptied $count item(s) from Recycle Bin") }
            refreshTrash()
        }
    }

    fun openUsbSheet() {
        _uiState.update { it.copy(showUsbSheet = true, usbStatusMessage = null) }
        refreshUsbDrives()
    }

    fun dismissUsbSheet() {
        _uiState.update { it.copy(showUsbSheet = false, usbStatusMessage = null) }
    }

    fun refreshUsbDrives() {
        val drives = usbOtgManager.listConnectedDrives()
        _uiState.update {
            it.copy(
                usbDrives = drives,
                activeUsbDrive = if (drives.any { d -> d.deviceId == it.activeUsbDrive?.deviceId }) it.activeUsbDrive else null,
                usbStatusMessage = if (drives.isEmpty()) null else it.usbStatusMessage
            )
        }
    }

    fun selectUsbDrive(drive: UsbDriveInfo) {
        if (drive.hasPermission) {
            mountAndLoadUsb(drive.deviceId)
        } else {
            _uiState.update { it.copy(usbStatusMessage = "Requesting USB permission...") }
            usbOtgManager.requestPermission(drive.deviceId) { granted ->
                if (granted) {
                    mountAndLoadUsb(drive.deviceId)
                } else {
                    _uiState.update { it.copy(usbStatusMessage = "USB permission denied") }
                }
            }
        }
    }

    private fun mountAndLoadUsb(deviceId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUsbLoading = true, usbStatusMessage = null) }
            val mounted = usbOtgManager.mountDrive(deviceId)
            if (mounted.isFailure) {
                _uiState.update {
                    it.copy(
                        isUsbLoading = false,
                        usbStatusMessage = "Mount failed: ${mounted.exceptionOrNull()?.message}"
                    )
                }
                return@launch
            }
            val driveInfo = mounted.getOrThrow()
            val listRes = usbOtgManager.listDirectory("/")
            _uiState.update {
                it.copy(
                    isUsbLoading = false,
                    activeUsbDrive = driveInfo,
                    usbCurrentPath = "/",
                    usbEntries = listRes.getOrDefault(emptyList()),
                    usbStatusMessage = listRes.exceptionOrNull()?.message
                )
            }
        }
    }

    fun openUsbEntry(entry: UsbFileEntry) {
        if (!entry.isDirectory) {
            copyUsbEntryToDownloads(entry)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isUsbLoading = true, usbStatusMessage = null) }
            val listRes = usbOtgManager.listDirectory(entry.path)
            _uiState.update {
                it.copy(
                    isUsbLoading = false,
                    usbCurrentPath = entry.path,
                    usbEntries = listRes.getOrDefault(emptyList()),
                    usbStatusMessage = listRes.exceptionOrNull()?.message
                )
            }
        }
    }

    fun navigateUsbUp() {
        val parent = UsbOtgManager.parentUsbPath(_uiState.value.usbCurrentPath)
        if (parent == null) {
            _uiState.update { it.copy(activeUsbDrive = null, usbEntries = emptyList(), usbCurrentPath = "/") }
            refreshUsbDrives()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isUsbLoading = true, usbStatusMessage = null) }
            val listRes = usbOtgManager.listDirectory(parent)
            _uiState.update {
                it.copy(
                    isUsbLoading = false,
                    usbCurrentPath = parent,
                    usbEntries = listRes.getOrDefault(emptyList()),
                    usbStatusMessage = listRes.exceptionOrNull()?.message
                )
            }
        }
    }

    fun copyUsbEntryToDownloads(entry: UsbFileEntry) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUsbLoading = true, usbStatusMessage = "Copying ${entry.name}...") }
            val res = usbOtgManager.copyToDownloads(entry)
            _uiState.update {
                it.copy(
                    isUsbLoading = false,
                    usbStatusMessage = if (res.isSuccess) {
                        "Copied to Downloads/${res.getOrNull()?.name}"
                    } else {
                        "Copy failed: ${res.exceptionOrNull()?.message}"
                    }
                )
            }
        }
    }

    fun deleteUsbEntry(entry: UsbFileEntry) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUsbLoading = true) }
            val res = usbOtgManager.deleteEntry(entry)
            val listRes = usbOtgManager.listDirectory(_uiState.value.usbCurrentPath)
            _uiState.update {
                it.copy(
                    isUsbLoading = false,
                    usbEntries = listRes.getOrDefault(emptyList()),
                    usbStatusMessage = if (res.isSuccess) "Deleted ${entry.name}" else "Delete failed: ${res.exceptionOrNull()?.message}"
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        usbOtgManager.closeActiveDrive()
    }

    fun addTab(path: String = _uiState.value.currentPath.ifBlank { "/storage/emulated/0" }) {
        val newTab = FolderTab(path = path)
        _uiState.update { state ->
            state.copy(tabs = state.tabs + newTab, activeTabId = newTab.id)
        }
        loadDirectory(path)
    }

    fun switchTab(tabId: String) {
        val target = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (target.id == _uiState.value.activeTabId) return
        _uiState.update { it.copy(activeTabId = target.id) }
        loadDirectory(target.path)
    }

    fun closeTab(tabId: String) {
        val current = _uiState.value
        val (remaining, nextActive) = closeTabState(current.tabs, current.activeTabId, tabId)
        if (remaining === current.tabs) return
        _uiState.update { it.copy(tabs = remaining, activeTabId = nextActive.id) }
        if (current.activeTabId == tabId) {
            loadDirectory(nextActive.path)
        }
    }

    companion object {
        internal fun closeTabState(
            tabs: List<FolderTab>,
            activeTabId: String,
            closingTabId: String
        ): Pair<List<FolderTab>, FolderTab> {
            if (tabs.size <= 1) return tabs to tabs.first()
            val idx = tabs.indexOfFirst { it.id == closingTabId }
            if (idx == -1) return tabs to (tabs.firstOrNull { it.id == activeTabId } ?: tabs.first())
            val remaining = tabs.filterNot { it.id == closingTabId }
            val nextActive = if (closingTabId == activeTabId) {
                remaining[idx.coerceAtMost(remaining.lastIndex)]
            } else {
                remaining.firstOrNull { it.id == activeTabId } ?: remaining.first()
            }
            return remaining to nextActive
        }
    }

    fun toggleTheme() {
        val current = preferencesRepository.preferences.value.themeMode
        val next = if (current == AppThemeMode.DARK) AppThemeMode.LIGHT else AppThemeMode.DARK
        preferencesRepository.setThemeMode(next)
    }

    fun toggleShowHiddenFiles() {
        val next = !_uiState.value.showHiddenFiles
        _uiState.update { it.copy(showHiddenFiles = next) }
        preferencesRepository.setShowHiddenFiles(next)
    }

    fun loadDirectory(path: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = getLocalFilesUseCase(path)) {
                is Resource.Success -> {
                    _uiState.update { state ->
                        val updatedTabs = state.tabs.map { tab ->
                            if (tab.id == state.activeTabId) tab.copy(path = path) else tab
                        }
                        state.copy(
                            isLoading = false,
                            currentPath = path,
                            tabs = updatedTabs,
                            items = res.data ?: emptyList(),
                            errorMessage = null
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = res.message ?: ("Failed to load directory: " + path)
                        )
                    }
                }
                is Resource.Loading -> {
                    _uiState.update { it.copy(isLoading = true) }
                }
            }
        }
    }

    fun refresh() {
        loadDirectory(_uiState.value.currentPath)
        loadStats()
    }

    fun navigateUp() {
        val current = _uiState.value.currentPath
        val parent = java.io.File(current).parentFile
        if (parent != null && parent.exists() && parent.canRead()) {
            loadDirectory(parent.absolutePath)
        }
    }

    private fun loadStats() {
        viewModelScope.launch {
            try {
                val stats = getStorageStatsUseCase()
                _uiState.update { it.copy(storageStats = stats) }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    fun setFilter(filter: LocalFileCategoryFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun setSortOrder(sortOrder: FileSortOrder) {
        _uiState.update { it.copy(sortOrder = sortOrder) }
        preferencesRepository.setDefaultSortOrder(sortOrder.name)
    }

    fun setViewMode(viewMode: FileViewMode) {
        _uiState.update { it.copy(viewMode = viewMode) }
        preferencesRepository.setDefaultViewMode(viewMode.name)
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSearchActive(active: Boolean) {
        _uiState.update {
            it.copy(
                isSearchActive = active,
                searchQuery = if (!active) "" else it.searchQuery,
                isDeepSearchActive = if (!active) false else it.isDeepSearchActive,
                deepSearchResults = if (!active) null else it.deepSearchResults
            )
        }
    }

    fun toggleItemSelection(item: StorageItem) {
        _uiState.update { current ->
            val updated = if (item.id in current.selectedItemIds) {
                current.selectedItemIds - item.id
            } else {
                current.selectedItemIds + item.id
            }
            current.copy(
                selectedItemIds = updated,
                isMultiSelectMode = updated.isNotEmpty()
            )
        }
    }

    fun selectAll() {
        _uiState.update { current ->
            val allIds = current.filteredItems.map { it.id }.toSet()
            current.copy(selectedItemIds = allIds, isMultiSelectMode = true)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedItemIds = emptySet(), isMultiSelectMode = false) }
    }

    fun toggleMultiSelectMode() {
        _uiState.update {
            val newMode = !it.isMultiSelectMode
            it.copy(
                isMultiSelectMode = newMode,
                selectedItemIds = if (!newMode) emptySet() else it.selectedItemIds
            )
        }
    }

    fun openPreview(item: StorageItem) {
        _uiState.update { it.copy(selectedForPreview = item) }
    }

    fun closePreview() {
        _uiState.update { it.copy(selectedForPreview = null) }
    }

    fun showCreateFolderDialog() {
        _uiState.update { it.copy(dialogState = DialogState.CreateFolder) }
    }

    fun showRenameDialog(item: StorageItem) {
        _uiState.update { it.copy(dialogState = DialogState.Rename(item)) }
    }

    fun showDeleteDialog(items: List<StorageItem>) {
        _uiState.update { it.copy(dialogState = DialogState.DeleteConfirm(items)) }
    }

    fun showInspectDialog(item: StorageItem) {
        _uiState.update { it.copy(dialogState = DialogState.Inspect(item)) }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(dialogState = null) }
    }

    fun createFolder(name: String) {
        viewModelScope.launch {
            val current = _uiState.value.currentPath
            dismissDialog()
            when (val res = createFolderUseCase(current, name)) {
                is Resource.Success -> {
                    _uiState.update { it.copy(userMessage = "Created folder '$name'") }
                    loadDirectory(current)
                }
                is Resource.Error -> {
                    _uiState.update { it.copy(userMessage = "Error: " + (res.message ?: "")) }
                }
                else -> Unit
            }
        }
    }

    fun renameItem(item: StorageItem, newName: String) {
        viewModelScope.launch {
            val current = _uiState.value.currentPath
            dismissDialog()
            when (val res = renameFileUseCase(item, newName)) {
                is Resource.Success -> {
                    _uiState.update { it.copy(userMessage = "Renamed to '$newName'") }
                    loadDirectory(current)
                }
                is Resource.Error -> {
                    _uiState.update { it.copy(userMessage = "Error: " + (res.message ?: "")) }
                }
                else -> Unit
            }
        }
    }

    fun deleteConfirmed(items: List<StorageItem>, moveToTrash: Boolean = false) {
        dismissDialog()
        if (moveToTrash && items.all { !it.isSaf }) {
            viewModelScope.launch {
                var moved = 0
                val failed = mutableListOf<String>()
                withContext(Dispatchers.IO) {
                    for (item in items) {
                        val res = trashManager.moveToTrash(File(item.path))
                        if (res.isSuccess) moved++ else failed.add(item.name)
                    }
                }
                _uiState.update {
                    it.copy(
                        selectedItemIds = emptySet(),
                        isMultiSelectMode = false,
                        userMessage = if (failed.isEmpty()) {
                            "Moved $moved item(s) to Recycle Bin"
                        } else {
                            "Moved $moved, failed ${failed.size}: ${failed.take(2).joinToString()}"
                        }
                    )
                }
                loadDirectory(_uiState.value.currentPath)
                refreshTrash()
            }
            return
        }

        operationJob?.cancel()
        operationJob = viewModelScope.launch {
            deleteFilesUseCase(items).collect { progress ->
                _uiState.update { it.copy(operationProgress = progress) }
                if (progress is FileOperationProgress.Completed) {
                    _uiState.update {
                        it.copy(
                            selectedItemIds = emptySet(),
                            isMultiSelectMode = false,
                            userMessage = progress.message
                        )
                    }
                    loadDirectory(_uiState.value.currentPath)
                } else if (progress is FileOperationProgress.Failed) {
                    _uiState.update {
                        it.copy(userMessage = "Delete failed: " + progress.message)
                    }
                }
            }
        }
    }

    fun copySelected(items: List<StorageItem>) {
        universalClipboard.copy(
            items.map { ClipboardEntry.LocalEntry(it.name, it.path, it.isDirectory, it.size) }
        )
        _uiState.update {
            it.copy(
                clipboard = ClipboardState(items = items, isCut = false),
                userMessage = "Copied " + items.size + " item(s) — paste locally or on any network share",
                selectedItemIds = emptySet(),
                isMultiSelectMode = false
            )
        }
    }

    fun cutSelected(items: List<StorageItem>) {
        universalClipboard.cut(
            items.map { ClipboardEntry.LocalEntry(it.name, it.path, it.isDirectory, it.size) }
        )
        _uiState.update {
            it.copy(
                clipboard = ClipboardState(items = items, isCut = true),
                userMessage = "Cut " + items.size + " item(s) — paste locally or on any network share",
                selectedItemIds = emptySet(),
                isMultiSelectMode = false
            )
        }
    }

    fun pasteClipboard() {
        val cb = _uiState.value.clipboard ?: return
        val dest = _uiState.value.currentPath
        operationJob?.cancel()
        operationJob = viewModelScope.launch {
            val flow = if (cb.isCut) moveFilesUseCase(cb.items, dest) else copyFilesUseCase(cb.items, dest)
            flow.collect { progress ->
                _uiState.update { it.copy(operationProgress = progress) }
                if (progress is FileOperationProgress.Completed) {
                    if (cb.isCut) universalClipboard.clearIfCut()
                    _uiState.update {
                        it.copy(
                            clipboard = if (cb.isCut) null else cb,
                            userMessage = progress.message
                        )
                    }
                    loadDirectory(dest)
                }
            }
        }
    }

    fun clearClipboard() {
        universalClipboard.clear()
        _uiState.update { it.copy(clipboard = null) }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    fun cancelOperation() {
        operationJob?.cancel()
        _uiState.update { it.copy(operationProgress = FileOperationProgress.Idle) }
    }
}
