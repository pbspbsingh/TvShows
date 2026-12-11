package com.pbs.tvshows.di

import com.pbs.tvshows.data.remote.PlaceholderRemoteDataSource
import com.pbs.tvshows.data.remote.ShowRemoteDataSource
import com.pbs.tvshows.data.repository.ShowRepository
import com.pbs.tvshows.data.repository.ShowRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindShowRepository(impl: ShowRepositoryImpl): ShowRepository

    /**
     * TODO: replace with a binding for the real remote data source once it is
     * implemented (see com.pbs.tvshows.data.remote.ShowRemoteDataSource).
     */
    @Binds
    @Singleton
    abstract fun bindRemoteDataSource(impl: PlaceholderRemoteDataSource): ShowRemoteDataSource
}