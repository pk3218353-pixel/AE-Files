package com.aefiles.es.feature.networkserver.di

import android.content.Context
import com.aefiles.es.feature.networkserver.data.repository.FtpServerRepositoryImpl
import com.aefiles.es.feature.networkserver.data.server.FtpServerManager
import com.aefiles.es.feature.networkserver.domain.repository.FtpServerRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkServerModule {

    @Provides
    @Singleton
    fun provideFtpServerRepository(
        @ApplicationContext context: Context,
        serverManager: FtpServerManager
    ): FtpServerRepository = FtpServerRepositoryImpl(context, serverManager)
}
