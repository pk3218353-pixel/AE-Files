package com.aefiles.es.feature.networkclient.domain.repository

import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import com.aefiles.es.feature.networkclient.domain.model.TransferTask
import kotlinx.coroutines.flow.Flow
import java.io.File

interface NetworkRepository {
    fun getSavedConnections(): Flow<List<ServerConnection>>
    suspend fun saveConnection(connection: ServerConnection)
    suspend fun deleteConnection(id: String)
    suspend fun testConnection(connection: ServerConnection): Result<Unit>
    suspend fun updateLastConnected(id: String)

    suspend fun listRemoteFiles(server: ServerConnection, remotePath: String): Result<List<RemoteFileItem>>
    suspend fun createRemoteDirectory(server: ServerConnection, remotePath: String): Result<Unit>
    suspend fun deleteRemoteItem(server: ServerConnection, item: RemoteFileItem): Result<Unit>

    fun getTransfers(): Flow<List<TransferTask>>
    fun downloadFile(server: ServerConnection, remoteItem: RemoteFileItem, targetLocalFolder: File? = null): String
    fun uploadFile(server: ServerConnection, localFile: File, remoteDestFolder: String): String
    fun cancelTransfer(taskId: String)
    fun clearCompletedTransfers()
}
