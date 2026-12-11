package com.pbs.tvshows.di

import com.pbs.tvshows.data.remote.MasterPlaylistRegistry
import com.pbs.tvshows.data.remote.InMemoryMasterPlaylistRegistry
import com.pbs.tvshows.data.remote.StreamResolver
import com.pbs.tvshows.data.remote.megaplays.MegaplaysStreamResolver
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class StreamModule {

    @Binds
    @Singleton
    abstract fun bindMasterPlaylistRegistry(impl: InMemoryMasterPlaylistRegistry): MasterPlaylistRegistry

    @Binds
    @Singleton
    abstract fun bindStreamResolver(impl: MegaplaysStreamResolver): StreamResolver
}
