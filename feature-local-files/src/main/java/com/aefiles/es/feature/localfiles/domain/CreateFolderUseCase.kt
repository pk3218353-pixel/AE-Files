package com.aefiles.es.feature.localfiles.domain

import com.aefiles.es.core.data.model.Resource
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.data.repository.LocalFilesRepository
import javax.inject.Inject

class CreateFolderUseCase @Inject constructor(
    private val repository: LocalFilesRepository
) {
    suspend operator fun invoke(parentPath: String, name: String): Resource<StorageItem> {
        return repository.createDirectory(parentPath, name)
    }
}