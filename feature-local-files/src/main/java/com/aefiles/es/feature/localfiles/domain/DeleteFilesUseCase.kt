package com.aefiles.es.feature.localfiles.domain

import com.aefiles.es.core.data.model.FileOperationProgress
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.data.repository.LocalFilesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class DeleteFilesUseCase @Inject constructor(
    private val repository: LocalFilesRepository
) {
    operator fun invoke(items: List<StorageItem>): Flow<FileOperationProgress> {
        return repository.deleteItems(items)
    }
}