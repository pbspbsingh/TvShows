package com.pbs.tvshows.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.pbs.tvshows.data.local.dao.ChannelDao
import com.pbs.tvshows.data.local.dao.EpisodeDao
import com.pbs.tvshows.data.local.dao.ShowDao
import com.pbs.tvshows.data.local.dao.SyncMetaDao
import com.pbs.tvshows.data.local.entity.Channel
import com.pbs.tvshows.data.local.entity.Episode
import com.pbs.tvshows.data.local.entity.Show
import com.pbs.tvshows.data.local.entity.SyncMeta

@Database(
    entities = [Channel::class, Show::class, Episode::class, SyncMeta::class],
    version = 1,
    exportSchema = true,
)
abstract class TvShowsDatabase : RoomDatabase() {
    abstract fun channelDao(): ChannelDao
    abstract fun showDao(): ShowDao
    abstract fun episodeDao(): EpisodeDao
    abstract fun syncMetaDao(): SyncMetaDao

    companion object {
        const val DATABASE_NAME = "tv_shows.db"
    }
}
