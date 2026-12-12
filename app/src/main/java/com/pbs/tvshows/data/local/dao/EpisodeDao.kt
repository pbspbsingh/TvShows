package com.pbs.tvshows.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.pbs.tvshows.data.local.entity.Episode
import kotlinx.coroutines.flow.Flow

@Dao
interface EpisodeDao {

    @Query("SELECT * FROM episodes WHERE showSlug = :showSlug ORDER BY airDate DESC, episodeUrl")
    fun observeByShow(showSlug: String): Flow<List<Episode>>

    @Query("SELECT COUNT(*) FROM episodes WHERE showSlug = :showSlug")
    suspend fun countByShow(showSlug: String): Int

    @Upsert
    suspend fun upsertAll(episodes: List<Episode>)
}
