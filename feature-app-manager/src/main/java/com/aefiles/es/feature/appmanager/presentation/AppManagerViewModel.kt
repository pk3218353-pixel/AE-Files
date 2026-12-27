package com.aefiles.es.feature.appmanager.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aefiles.es.feature.appmanager.data.AppManagerRepository
import com.aefiles.es.feature.appmanager.domain.model.ApkExportProgress
import com.aefiles.es.feature.appmanager.domain.model.AppFilter
import com.aefiles.es.feature.appmanager.domain.model.AppInfoItem
import com.aefiles.es.feature.appmanager.domain.model.AppSortOrder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class AppManagerUiState(
    val allApps: List<AppInfoItem> = emptyList(),
    val filteredApps: List<AppInfoItem> = emptyList(),
    val userAppsCount: Int = 0,
    val systemAppsCount: Int = 0,
    val totalApkBytes: Long = 0L,
    val currentFilter: AppFilter = AppFilter.USER_APPS,
    val currentSort: AppSortOrder = AppSortOrder.NAME_ASC,
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val selectedPackages: Set<String> = emptySet(),
    val isMultiSelectMode: Boolean = false,
    val exportProgress: ApkExportProgress? = null,
    val isLoading: Boolean = false,
    val userMessage: String? = null
)

@HiltViewModel
class AppManagerViewModel @Inject constructor(
    private val repository: AppManagerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppManagerUiState())
    val uiState: StateFlow<AppManagerUiState> = _uiState.asStateFlow()

    init {
        loadInstalledApps()
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val apps = repository.getInstalledApps()
            val userCount = apps.count { !it.isSystemApp }
            val sysCount = apps.count { it.isSystemApp }
            val totalBytes = apps.sumOf { it.apkSizeBytes }

            _uiState.update {
                it.copy(
                    allApps = apps,
                    userAppsCount = userCount,
                    systemAppsCount = sysCount,
                    totalApkBytes = totalBytes,
                    isLoading = false
                )
            }
            applyFilterAndSort()
        }
    }

    fun setFilter(filter: AppFilter) {
        _uiState.update { it.copy(currentFilter = filter) }
        applyFilterAndSort()
    }

    fun setSortOrder(sort: AppSortOrder) {
        _uiState.update { it.copy(currentSort = sort) }
        applyFilterAndSort()
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        applyFilterAndSort()
    }

    fun openSearch() {
        _uiState.update { it.copy(isSearching = true) }
    }

    fun closeSearch() {
        _uiState.update { it.copy(isSearching = false, searchQuery = "") }
        applyFilterAndSort()
    }

    private fun applyFilterAndSort() {
        val state = _uiState.value
        var filtered = state.allApps

        // Filter by System / User
        filtered = when (state.currentFilter) {
            AppFilter.USER_APPS -> filtered.filter { !it.isSystemApp }
            AppFilter.SYSTEM_APPS -> filtered.filter { it.isSystemApp }
            AppFilter.ALL -> filtered
        }

        // Filter by Search Query
        if (state.searchQuery.isNotBlank()) {
            val q = state.searchQuery.lowercase()
            filtered = filtered.filter {
                it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }

        // Sort
        filtered = when (state.currentSort) {
            AppSortOrder.NAME_ASC -> filtered.sortedBy { it.appName.lowercase() }
            AppSortOrder.SIZE_DESC -> filtered.sortedByDescending { it.apkSizeBytes }
            AppSortOrder.INSTALL_DATE_DESC -> filtered.sortedByDescending { it.installTimeMillis }
            AppSortOrder.UPDATE_DATE_DESC -> filtered.sortedByDescending { it.lastUpdateTimeMillis }
        }

        _uiState.update { it.copy(filteredApps = filtered) }
    }

    fun toggleSelection(packageName: String) {
        _uiState.update { state ->
            val updated = state.selectedPackages.toMutableSet()
            if (updated.contains(packageName)) {
                updated.remove(packageName)
            } else {
                updated.add(packageName)
            }
            state.copy(
                selectedPackages = updated,
                isMultiSelectMode = updated.isNotEmpty()
            )
        }
    }

    fun selectAll() {
        val allPkgs = _uiState.value.filteredApps.map { it.packageName }.toSet()
        _uiState.update { it.copy(selectedPackages = allPkgs, isMultiSelectMode = true) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedPackages = emptySet(), isMultiSelectMode = false) }
    }

    fun toggleMultiSelectMode() {
        _uiState.update { state ->
            val next = !state.isMultiSelectMode
            state.copy(
                isMultiSelectMode = next,
                selectedPackages = if (!next) emptySet() else state.selectedPackages
            )
        }
    }

    fun exportSingleApk(app: AppInfoItem) {
        viewModelScope.launch {
            try {
                val destDir = withContext(Dispatchers.IO) { repository.getDefaultBackupDirectory() }
                val target = repository.exportApk(app, destDir)
                val message = if (app.isSplitApp) {
                    "Split app: a standalone APK won't work on other phones. Saved ${target.name} bundle to Documents/Ae File Explorer/APKs (install with SAI / APKMirror Installer)."
                } else {
                    "Saved to Documents/Ae File Explorer/APKs/${target.name}"
                }
                _uiState.update { it.copy(userMessage = message) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(userMessage = "Export failed: " + (e.localizedMessage ?: "Unknown error"))
                }
            }
        }
    }

    fun prepareShareFile(app: AppInfoItem, onReady: (File) -> Unit) {
        viewModelScope.launch {
            try {
                if (app.isSplitApp) {
                    _uiState.update {
                        it.copy(
                            exportProgress = ApkExportProgress(
                                currentAppName = "Bundling ${app.appName} splits...",
                                processedCount = 0,
                                totalCount = 1
                            )
                        )
                    }
                }
                val file = repository.prepareShareFile(app)
                if (app.isSplitApp) {
                    _uiState.update { it.copy(exportProgress = null) }
                }
                onReady(file)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        exportProgress = null,
                        userMessage = "Share failed: " + (e.localizedMessage ?: "Unknown error")
                    )
                }
            }
        }
    }

    fun exportSelectedApks() {
        val selectedApps = _uiState.value.allApps.filter { _uiState.value.selectedPackages.contains(it.packageName) }
        if (selectedApps.isEmpty()) return

        viewModelScope.launch {
            val destDir = withContext(Dispatchers.IO) { repository.getDefaultBackupDirectory() }
            repository.batchExportApks(selectedApps, destDir).collect { progress ->
                if (progress.isCompleted) {
                    val savedCount = progress.exportedFiles.size
                    val splitNote = if (progress.splitBundleCount > 0) {
                        " (${progress.splitBundleCount} split .apks — standalone APK won't work)"
                    } else {
                        ""
                    }
                    val msg = when {
                        savedCount == 0 && progress.error != null -> "Backup failed: ${progress.error}"
                        progress.failedCount > 0 -> "Backed up $savedCount app(s)$splitNote, ${progress.failedCount} failed (${progress.error ?: "error"})"
                        else -> "Backed up $savedCount app(s)$splitNote to Documents/Ae File Explorer/APKs"
                    }
                    _uiState.update {
                        it.copy(
                            exportProgress = null,
                            isMultiSelectMode = false,
                            selectedPackages = emptySet(),
                            userMessage = msg
                        )
                    }
                } else {
                    _uiState.update { it.copy(exportProgress = progress) }
                }
            }
        }
    }

    fun launchApp(packageName: String) {
        if (!repository.launchApp(packageName)) {
            _uiState.update { it.copy(userMessage = "Cannot launch this application") }
        }
    }

    fun openAppDetails(packageName: String) {
        repository.openAppDetails(packageName)
    }

    fun dismissExportProgress() {
        _uiState.update { it.copy(exportProgress = null) }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }
}
