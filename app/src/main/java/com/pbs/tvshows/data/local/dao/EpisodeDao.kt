package com.pbs.tvshows.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.pbs.tvshows.data.local.entity.Episode
import kotlinx.coroutines.flow.Flow

@Dao
interface EpisodeDao {

    @Query("SELECT * FROM episodes WHERE showId = :showId ORDER BY season, episodeNumber")
    fun observeByShow(showId: Long): Flow<List<Episode>>

    @Query("SELECT * FROM episodes WHERE id = :episodeId")
    suspend fun getById(episodeId: Long): Episode?

    @Upsert
    suspend fun upsertAll(episodes: List<Episode>)
}