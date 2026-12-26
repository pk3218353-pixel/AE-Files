package com.aefiles.es.feature.localfiles.domain

import com.aefiles.es.core.data.model.Resource
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.data.repository.LocalFilesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class SearchFilesUseCase @Inject constructor(
    private val repository: LocalFilesRepository
) {
    operator fun invoke(rootPath: String, query: String): Flow<Resource<List<StorageItem>>> {
        return repository.searchFiles(rootPath, query)
    }
}