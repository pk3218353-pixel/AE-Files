package com.aefiles.es.feature.localfiles.domain

import com.aefiles.es.core.data.model.FileCategory
import com.aefiles.es.core.data.model.Resource
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.data.repository.LocalFilesRepository
import javax.inject.Inject

class GetLocalFilesUseCase @Inject constructor(
    private val repository: LocalFilesRepository
) {
    suspend operator fun invoke(path: String?): Resource<List<StorageItem>> {
        return if (path.isNullOrBlank()) {
            val roots = repository.getRootDirectories()
            if (roots.isNotEmpty()) {
                repository.getFiles(roots.first().path)
            } else {
                repository.getFiles("")
            }
        } else {
            repository.getFiles(path)
        }
    }

    suspend fun getRoots(): List<StorageItem> {
        return repository.getRootDirectories()
    }

    suspend fun getByCategory(category: FileCategory): Resource<List<StorageItem>> {
        return repository.getMediaStoreFiles(category)
    }

    suspend fun getSafFiles(treeUriString: String): Resource<List<StorageItem>> {
        return repository.getSafFiles(treeUriString)
    }
}