package com.aefiles.es.feature.networkclient.di

import android.content.Context
import androidx.room.Room
import com.aefiles.es.feature.networkclient.data.local.NetworkDatabase
import com.aefiles.es.feature.networkclient.data.local.ServerConnectionDao
import com.aefiles.es.feature.networkclient.data.repository.NetworkRepositoryImpl
import com.aefiles.es.feature.networkclient.domain.repository.NetworkRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkModule {

    @Binds
    @Singleton
    abstract fun bindNetworkRepository(impl: NetworkRepositoryImpl): NetworkRepository

    companion object {
        @Provides
        @Singleton
        fun provideNetworkDatabase(@ApplicationContext context: Context): NetworkDatabase {
            return Room.databaseBuilder(
                context,
                NetworkDatabase::class.java,
                "aefiles_network_database.db"
            ).fallbackToDestructiveMigration().build()
        }

        @Provides
        fun provideServerConnectionDao(database: NetworkDatabase): ServerConnectionDao {
            return database.serverConnectionDao()
        }
    }
}
