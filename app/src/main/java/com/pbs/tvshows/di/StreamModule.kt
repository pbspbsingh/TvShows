package com.pbs.tvshows.di

import com.pbs.tvshows.data.remote.InMemoryMasterPlaylistRegistry
import com.pbs.tvshows.data.remote.MasterPlaylistRegistry
import com.pbs.tvshows.data.remote.StreamResolver
import com.pbs.tvshows.data.remote.megaplays.MegaplaysStreamResolver
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class StreamModule {

    @Binds
    @Singleton
    abstract fun bindStreamResolver(impl: MegaplaysStreamResolver): StreamResolver

    companion object {
        // Not @Inject-constructible: its constructor takes TTL + clock defaults,
        // which Dagger cannot provide.
        @Provides
        @Singleton
        fun provideMasterPlaylistRegistry(): MasterPlaylistRegistry =
            InMemoryMasterPlaylistRegistry()
    }
}