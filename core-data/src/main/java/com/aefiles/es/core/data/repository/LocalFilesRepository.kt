package com.aefiles.es.core.data.repository

import com.aefiles.es.core.data.model.FileCategory
import com.aefiles.es.core.data.model.FileOperationProgress
import com.aefiles.es.core.data.model.Resource
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.data.model.StorageStats
import kotlinx.coroutines.flow.Flow

interface LocalFilesRepository {
    suspend fun getFiles(directoryPath: String): Resource<List<StorageItem>>
    fun observeFiles(directoryPath: String): Flow<Resource<List<StorageItem>>>
    suspend fun getRootDirectories(): List<StorageItem>
    suspend fun getStorageStats(path: String? = null): StorageStats
    suspend fun getMediaStoreFiles(category: FileCategory): Resource<List<StorageItem>>
    suspend fun getSafFiles(treeUriString: String): Resource<List<StorageItem>>
    fun copyItems(sources: List<StorageItem>, targetDirectoryPath: String): Flow<FileOperationProgress>
    fun moveItems(sources: List<StorageItem>, targetDirectoryPath: String): Flow<FileOperationProgress>
    fun deleteItems(items: List<StorageItem>): Flow<FileOperationProgress>
    suspend fun renameItem(item: StorageItem, newName: String): Resource<StorageItem>
    suspend fun createDirectory(parentPath: String, name: String): Resource<StorageItem>
    fun searchFiles(rootPath: String, query: String): Flow<Resource<List<StorageItem>>>
}