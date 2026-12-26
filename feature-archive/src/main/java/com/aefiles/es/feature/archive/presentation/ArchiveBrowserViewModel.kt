package com.aefiles.es.feature.archive.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aefiles.es.feature.archive.data.ArchiveManager
import com.aefiles.es.feature.archive.domain.model.ArchiveCompressionOptions
import com.aefiles.es.feature.archive.domain.model.ArchiveEntryItem
import com.aefiles.es.feature.archive.domain.model.ArchiveFormat
import com.aefiles.es.feature.archive.domain.model.ArchiveOperationProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class ArchiveBrowserUiState(
    val archiveFile: File? = null,
    val format: ArchiveFormat = ArchiveFormat.UNKNOWN,
    val allEntries: List<ArchiveEntryItem> = emptyList(),
    val currentPath: String = "",
    val pathSegments: List<String> = listOf("Root"),
    val displayedEntries: List<ArchiveEntryItem> = emptyList(),
    val selectedEntryPaths: Set<String> = emptySet(),
    val isMultiSelectMode: Boolean = false,
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val isEncrypted: Boolean = false,
    val passwordPromptVisible: Boolean = false,
    val passwordError: String? = null,
    val operationProgress: ArchiveOperationProgress = ArchiveOperationProgress.Idle,
    val isLoading: Boolean = false,
    val userMessage: String? = null
)

@HiltViewModel
class ArchiveBrowserViewModel @Inject constructor(
    private val archiveManager: ArchiveManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArchiveBrowserUiState())
    val uiState: StateFlow<ArchiveBrowserUiState> = _uiState.asStateFlow()

    private var currentPassword: String? = null

    fun loadArchive(file: File, password: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, archiveFile = file, format = ArchiveFormat.fromFile(file)) }
            try {
                currentPassword = password
                val isEncrypted = archiveManager.isEncrypted(file)
                val entries = archiveManager.listEntries(file, password)
                _uiState.update {
                    it.copy(
                        allEntries = entries,
                        isEncrypted = isEncrypted,
                        isLoading = false,
                        passwordPromptVisible = false,
                        passwordError = null
                    )
                }
                navigateToPath("")
            } catch (e: Exception) {
                if (e.message?.contains("password", ignoreCase = true) == true) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isEncrypted = true,
                            passwordPromptVisible = true,
                            passwordError = if (password != null) "Incorrect password" else null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            userMessage = "Failed to load archive: " + (e.localizedMessage ?: "Unknown error")
                        )
                    }
                }
            }
        }
    }

    fun navigateToPath(path: String) {
        val normalized = path.trim('/')
        val segments = if (normalized.isEmpty()) listOf("Root") else listOf("Root") + normalized.split('/')
        
        val all = _uiState.value.allEntries
        val currentItems = if (normalized.isEmpty()) {
            all.filter { it.parentPath.isEmpty() }
        } else {
            all.filter { it.parentPath == normalized }
        }

        _uiState.update {
            it.copy(
                currentPath = normalized,
                pathSegments = segments,
                displayedEntries = currentItems.sortedWith(compareByDescending<ArchiveEntryItem> { it.isDirectory }.thenBy { it.name.lowercase() })
            )
        }
    }

    fun onEntryClick(entry: ArchiveEntryItem) {
        if (entry.isDirectory) {
            val nextPath = if (_uiState.value.currentPath.isEmpty()) entry.name else _uiState.value.currentPath + "/" + entry.name
            navigateToPath(nextPath)
        } else {
            if (_uiState.value.isMultiSelectMode) {
                toggleSelection(entry.entryPath)
            }
        }
    }

    fun toggleSelection(entryPath: String) {
        _uiState.update { state ->
            val updated = state.selectedEntryPaths.toMutableSet()
            if (updated.contains(entryPath)) {
                updated.remove(entryPath)
            } else {
                updated.add(entryPath)
            }
            state.copy(
                selectedEntryPaths = updated,
                isMultiSelectMode = updated.isNotEmpty()
            )
        }
    }

    fun selectAll() {
        val allPaths = _uiState.value.displayedEntries.map { it.entryPath }.toSet()
        _uiState.update { it.copy(selectedEntryPaths = allPaths, isMultiSelectMode = true) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedEntryPaths = emptySet(), isMultiSelectMode = false) }
    }

    fun extractArchive(destinationDir: File, selectedOnly: Boolean = false) {
        val file = _uiState.value.archiveFile ?: return
        val selected = if (selectedOnly) _uiState.value.selectedEntryPaths else null

        viewModelScope.launch {
            archiveManager.extractArchive(
                archiveFile = file,
                destinationDir = destinationDir,
                password = currentPassword,
                selectedEntries = selected
            ).collect { progress ->
                _uiState.update { it.copy(operationProgress = progress) }
            }
        }
    }

    fun createArchive(
        sourceFiles: List<File>,
        outputFile: File,
        options: ArchiveCompressionOptions
    ) {
        viewModelScope.launch {
            if (options.format == ArchiveFormat.TAR || options.format == ArchiveFormat.TAR_GZ) {
                archiveManager.createTarArchive(
                    sourceFiles = sourceFiles,
                    outputTarFile = outputFile,
                    gzip = options.format == ArchiveFormat.TAR_GZ
                ).collect { progress ->
                    _uiState.update { it.copy(operationProgress = progress) }
                }
            } else {
                archiveManager.createZipArchive(
                    sourceFiles = sourceFiles,
                    outputZipFile = outputFile,
                    options = options
                ).collect { progress ->
                    _uiState.update { it.copy(operationProgress = progress) }
                }
            }
        }
    }

    fun dismissPasswordPrompt() {
        _uiState.update { it.copy(passwordPromptVisible = false) }
    }

    fun dismissProgressDialog() {
        _uiState.update { it.copy(operationProgress = ArchiveOperationProgress.Idle) }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }
}
