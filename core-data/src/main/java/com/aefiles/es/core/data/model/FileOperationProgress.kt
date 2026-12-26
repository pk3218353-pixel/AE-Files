package com.aefiles.es.core.data.model

sealed interface FileOperationProgress {
    data object Idle : FileOperationProgress

    data class InProgress(
        val type: OperationType,
        val currentFileName: String,
        val completedCount: Int,
        val totalCount: Int,
        val bytesProcessed: Long = 0L,
        val totalBytes: Long = 0L
    ) : FileOperationProgress {
        val percentage: Float
            get() = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    }

    data class Completed(
        val type: OperationType,
        val affectedCount: Int,
        val message: String
    ) : FileOperationProgress

    data class Failed(
        val type: OperationType,
        val message: String,
        val cause: Throwable? = null
    ) : FileOperationProgress
}