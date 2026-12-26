package com.aefiles.es.feature.localfiles.domain

import com.aefiles.es.core.data.model.FileOperationProgress
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.data.repository.LocalFilesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class MoveFilesUseCase @Inject constructor(
    private val repository: LocalFilesRepository
) {
    operator fun invoke(
        sources: List<StorageItem>,
        targetDirectoryPath: String
    ): Flow<FileOperationProgress> {
        return repository.moveItems(sources, targetDirectoryPath)
    }
}