package com.pbs.tvshows.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.pbs.tvshows.data.local.dao.EpisodeDao
import com.pbs.tvshows.data.local.dao.ShowDao
import com.pbs.tvshows.data.local.entity.Episode
import com.pbs.tvshows.data.local.entity.Show

@Database(
    entities = [Show::class, Episode::class],
    version = 1,
    exportSchema = true,
)
abstract class TvShowsDatabase : RoomDatabase() {
    abstract fun showDao(): ShowDao
    abstract fun episodeDao(): EpisodeDao

    companion object {
        const val DATABASE_NAME = "tv_shows.db"
    }
}