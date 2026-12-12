package com.pbs.tvshows.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.pbs.tvshows.data.local.entity.Channel
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {

    /** Natural (scrape) order — no explicit ORDER BY. */
    @Query("SELECT * FROM channels")
    fun observeAll(): Flow<List<Channel>>

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun count(): Int

    @Upsert
    suspend fun upsertAll(channels: List<Channel>)
}
