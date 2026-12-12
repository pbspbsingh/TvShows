package com.pbs.tvshows.di

import android.content.Context
import androidx.room.Room
import com.pbs.tvshows.data.local.TvShowsDatabase
import com.pbs.tvshows.data.local.dao.ChannelDao
import com.pbs.tvshows.data.local.dao.EpisodeDao
import com.pbs.tvshows.data.local.dao.ShowDao
import com.pbs.tvshows.data.local.dao.SyncMetaDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TvShowsDatabase =
        Room.databaseBuilder(context, TvShowsDatabase::class.java, TvShowsDatabase.DATABASE_NAME)
            .build()

    @Provides
    fun provideChannelDao(database: TvShowsDatabase): ChannelDao = database.channelDao()

    @Provides
    fun provideShowDao(database: TvShowsDatabase): ShowDao = database.showDao()

    @Provides
    fun provideEpisodeDao(database: TvShowsDatabase): EpisodeDao = database.episodeDao()

    @Provides
    fun provideSyncMetaDao(database: TvShowsDatabase): SyncMetaDao = database.syncMetaDao()
}
