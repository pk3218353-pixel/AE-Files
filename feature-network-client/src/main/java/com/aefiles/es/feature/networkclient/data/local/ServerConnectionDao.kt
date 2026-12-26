package com.aefiles.es.feature.networkclient.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ServerConnectionDao {
    @Query("SELECT * FROM server_connections ORDER BY lastConnectedAt DESC, createdAt DESC")
    fun getAllConnections(): Flow<List<ServerConnectionEntity>>

    @Query("SELECT * FROM server_connections WHERE id = :id")
    suspend fun getConnectionById(id: String): ServerConnectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConnection(entity: ServerConnectionEntity)

    @Update
    suspend fun updateConnection(entity: ServerConnectionEntity)

    @Query("DELETE FROM server_connections WHERE id = :id")
    suspend fun deleteConnectionById(id: String)

    @Query("UPDATE server_connections SET lastConnectedAt = :timestamp WHERE id = :id")
    suspend fun updateLastConnected(id: String, timestamp: Long)
}
