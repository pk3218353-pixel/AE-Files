package com.aefiles.es.feature.networkclient.data.repository

import com.aefiles.es.feature.networkclient.data.local.CredentialCipher
import com.aefiles.es.feature.networkclient.data.local.ServerConnectionDao
import com.aefiles.es.feature.networkclient.data.local.ServerConnectionEntity
import com.aefiles.es.feature.networkclient.data.protocol.FtpClientManager
import com.aefiles.es.feature.networkclient.data.protocol.SftpClientManager
import com.aefiles.es.feature.networkclient.data.protocol.SmbClientManager
import com.aefiles.es.feature.networkclient.data.protocol.WebDavClientManager
import com.aefiles.es.feature.networkclient.data.transfer.TransferQueueManager
import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import com.aefiles.es.feature.networkclient.domain.model.TransferTask
import com.aefiles.es.feature.networkclient.domain.repository.NetworkRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetworkRepositoryImpl @Inject constructor(
    private val dao: ServerConnectionDao,
    private val smbManager: SmbClientManager,
    private val ftpManager: FtpClientManager,
    private val webDavManager: WebDavClientManager,
    private val sftpManager: SftpClientManager,
    private val transferManager: TransferQueueManager,
    private val credentialCipher: CredentialCipher
) : NetworkRepository {

    override fun getSavedConnections(): Flow<List<ServerConnection>> =
        dao.getAllConnections().map { list ->
            list.map { entity ->
                entity.toDomain().let { conn ->
                    conn.copy(password = credentialCipher.decrypt(conn.password))
                }
            }
        }

    override suspend fun saveConnection(connection: ServerConnection) {
        val encrypted = connection.copy(password = credentialCipher.encrypt(connection.password))
        dao.insertConnection(ServerConnectionEntity.fromDomain(encrypted))
    }

    override suspend fun deleteConnection(id: String) {
        dao.deleteConnectionById(id)
    }

    override suspend fun testConnection(connection: ServerConnection): Result<Unit> =
        when (connection.protocol) {
            NetworkProtocol.SMB -> smbManager.testConnection(connection)
            NetworkProtocol.FTP -> ftpManager.testConnection(connection)
            NetworkProtocol.WEBDAV -> webDavManager.testConnection(connection)
            NetworkProtocol.SFTP -> sftpManager.testConnection(connection)
        }

    override suspend fun updateLastConnected(id: String) {
        dao.updateLastConnected(id, System.currentTimeMillis())
    }

    override suspend fun listRemoteFiles(server: ServerConnection, remotePath: String): Result<List<RemoteFileItem>> =
        when (server.protocol) {
            NetworkProtocol.SMB -> smbManager.listDirectory(server, remotePath)
            NetworkProtocol.FTP -> ftpManager.listDirectory(server, remotePath)
            NetworkProtocol.WEBDAV -> webDavManager.listDirectory(server, remotePath)
            NetworkProtocol.SFTP -> sftpManager.listDirectory(server, remotePath)
        }

    override suspend fun createRemoteDirectory(server: ServerConnection, remotePath: String): Result<Unit> =
        when (server.protocol) {
            NetworkProtocol.SMB -> smbManager.createDirectory(server, remotePath)
            NetworkProtocol.FTP -> ftpManager.createDirectory(server, remotePath)
            NetworkProtocol.WEBDAV -> webDavManager.createDirectory(server, remotePath)
            NetworkProtocol.SFTP -> sftpManager.createDirectory(server, remotePath)
        }

    override suspend fun deleteRemoteItem(server: ServerConnection, item: RemoteFileItem): Result<Unit> =
        when (server.protocol) {
            NetworkProtocol.SMB -> smbManager.delete(server, item.path, item.isDirectory)
            NetworkProtocol.FTP -> ftpManager.delete(server, item.path, item.isDirectory)
            NetworkProtocol.WEBDAV -> webDavManager.delete(server, item.path)
            NetworkProtocol.SFTP -> sftpManager.delete(server, item.path, item.isDirectory)
        }

    override fun getTransfers(): Flow<List<TransferTask>> = transferManager.transfers

    override fun downloadFile(server: ServerConnection, remoteItem: RemoteFileItem, targetLocalFolder: File?): String =
        transferManager.enqueueDownload(server, remoteItem, targetLocalFolder)

    override fun uploadFile(server: ServerConnection, localFile: File, remoteDestFolder: String): String =
        transferManager.enqueueUpload(server, localFile, remoteDestFolder)

    override fun cancelTransfer(taskId: String) = transferManager.cancelTransfer(taskId)

    override fun clearCompletedTransfers() = transferManager.clearCompleted()
}
