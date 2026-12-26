package com.aefiles.es.feature.localfiles.domain

import com.aefiles.es.core.data.model.Resource
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.data.repository.LocalFilesRepository
import javax.inject.Inject

class RenameFileUseCase @Inject constructor(
    private val repository: LocalFilesRepository
) {
    suspend operator fun invoke(item: StorageItem, newName: String): Resource<StorageItem> {
        return repository.renameItem(item, newName)
    }
}