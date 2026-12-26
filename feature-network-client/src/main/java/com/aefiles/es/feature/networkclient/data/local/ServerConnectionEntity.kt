package com.aefiles.es.feature.networkclient.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection

@Entity(tableName = "server_connections")
data class ServerConnectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val protocol: String,
    val host: String,
    val port: Int,
    val username: String,
    val password: String,
    val anonymous: Boolean,
    val shareName: String,
    val basePath: String,
    val isSecured: Boolean,
    val createdAt: Long,
    val lastConnectedAt: Long
) {
    fun toDomain(): ServerConnection = ServerConnection(
        id = id,
        name = name,
        protocol = try { NetworkProtocol.valueOf(protocol) } catch (e: Exception) { NetworkProtocol.SMB },
        host = host,
        port = port,
        username = username,
        password = password,
        anonymous = anonymous,
        shareName = shareName,
        basePath = basePath,
        isSecured = isSecured,
        createdAt = createdAt,
        lastConnectedAt = lastConnectedAt
    )

    companion object {
        fun fromDomain(domain: ServerConnection): ServerConnectionEntity = ServerConnectionEntity(
            id = domain.id,
            name = domain.name,
            protocol = domain.protocol.name,
            host = domain.host,
            port = domain.port,
            username = domain.username,
            password = domain.password,
            anonymous = domain.anonymous,
            shareName = domain.shareName,
            basePath = domain.basePath,
            isSecured = domain.isSecured,
            createdAt = domain.createdAt,
            lastConnectedAt = domain.lastConnectedAt
        )
    }
}
