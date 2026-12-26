package com.aefiles.es.feature.archive.domain.model

import java.io.File

sealed class ArchiveOperationProgress {
    object Idle : ArchiveOperationProgress()
    
    data class InProgress(
        val currentFileName: String,
        val processedItems: Int,
        val totalItems: Int,
        val processedBytes: Long,
        val totalBytes: Long,
        val progressPercentage: Int
    ) : ArchiveOperationProgress()

    data class Success(
        val message: String,
        val outputDirectory: File? = null,
        val outputFile: File? = null
    ) : ArchiveOperationProgress()

    data class Error(
        val message: String,
        val throwable: Throwable? = null
    ) : ArchiveOperationProgress()

    data class PasswordRequired(
        val archiveFile: File,
        val isInvalidPassword: Boolean = false
    ) : ArchiveOperationProgress()
}
