package com.aefiles.es.feature.networkclient.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [ServerConnectionEntity::class], version = 1, exportSchema = false)
abstract class NetworkDatabase : RoomDatabase() {
    abstract fun serverConnectionDao(): ServerConnectionDao
}
