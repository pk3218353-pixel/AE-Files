package com.aefiles.es.feature.storageanalyzer.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aefiles.es.feature.storageanalyzer.data.StorageAnalyzerRepository
import com.aefiles.es.feature.storageanalyzer.domain.model.AnalyzedFileItem
import com.aefiles.es.feature.storageanalyzer.domain.model.StorageAnalysisReport
import com.aefiles.es.feature.storageanalyzer.domain.model.StorageCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class StorageAnalyzerUiState(
    val report: StorageAnalysisReport = StorageAnalysisReport(),
    val isScanning: Boolean = false,
    val selectedCategory: StorageCategory? = null,
    val categoryFiles: List<AnalyzedFileItem> = emptyList(),
    val isLoadingCategoryFiles: Boolean = false,
    val showDuplicatesSheet: Boolean = false,
    val userMessage: String? = null
)

@HiltViewModel
class StorageAnalyzerViewModel @Inject constructor(
    private val repository: StorageAnalyzerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StorageAnalyzerUiState())
    val uiState: StateFlow<StorageAnalyzerUiState> = _uiState.asStateFlow()

    init {
        startScan()
    }

    fun startScan() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            repository.scanStorage().collect { report ->
                _uiState.update {
                    it.copy(
                        report = report,
                        isScanning = report.isScanning
                    )
                }
            }
        }
    }

    fun selectCategory(category: StorageCategory) {
        viewModelScope.launch {
            _uiState.update { it.copy(selectedCategory = category, isLoadingCategoryFiles = true) }
            val files = repository.getFilesForCategory(category)
            _uiState.update { it.copy(categoryFiles = files, isLoadingCategoryFiles = false) }
        }
    }

    fun dismissCategorySheet() {
        _uiState.update { it.copy(selectedCategory = null, categoryFiles = emptyList()) }
    }

    fun openDuplicatesSheet() {
        _uiState.update { it.copy(showDuplicatesSheet = true) }
    }

    fun dismissDuplicatesSheet() {
        _uiState.update { it.copy(showDuplicatesSheet = false) }
    }

    fun deleteFile(file: File) {
        viewModelScope.launch {
            val name = file.name
            if (file.delete()) {
                _uiState.update { state ->
                    val updatedLargest = state.report.largestFiles.filter { it.file.absolutePath != file.absolutePath }
                    val updatedCatFiles = state.categoryFiles.filter { it.file.absolutePath != file.absolutePath }
                    val updatedGroups = state.report.duplicateGroups
                        .map { group -> group.copy(files = group.files.filter { it.file.absolutePath != file.absolutePath }) }
                        .filter { it.files.size >= 2 }
                    val updatedDupCount = updatedGroups.sumOf { (it.files.size - 1).coerceAtLeast(0) }
                    state.copy(
                        report = state.report.copy(
                            largestFiles = updatedLargest,
                            duplicateGroups = updatedGroups,
                            duplicateFilesCount = updatedDupCount
                        ),
                        categoryFiles = updatedCatFiles,
                        userMessage = "Deleted " + name
                    )
                }
            } else {
                _uiState.update { it.copy(userMessage = "Could not delete " + name) }
            }
        }
    }

    fun cleanEmptyFolders() {
        viewModelScope.launch {
            val count = repository.cleanEmptyFolders()
            _uiState.update {
                it.copy(
                    report = it.report.copy(emptyFoldersCount = 0),
                    userMessage = "Removed " + count + " empty folders"
                )
            }
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }
}
