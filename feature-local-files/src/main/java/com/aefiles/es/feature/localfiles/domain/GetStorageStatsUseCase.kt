package com.aefiles.es.feature.localfiles.domain

import com.aefiles.es.core.data.model.StorageStats
import com.aefiles.es.core.data.repository.LocalFilesRepository
import javax.inject.Inject

class GetStorageStatsUseCase @Inject constructor(
    private val repository: LocalFilesRepository
) {
    suspend operator fun invoke(path: String? = null): StorageStats {
        return repository.getStorageStats(path)
    }
}
