package com.pbs.tvshows.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.pbs.tvshows.data.local.entity.Show
import kotlinx.coroutines.flow.Flow

@Dao
interface ShowDao {

    @Query("SELECT * FROM shows ORDER BY title")
    fun observeAll(): Flow<List<Show>>

    @Query("SELECT * FROM shows WHERE id = :showId")
    fun observeById(showId: Long): Flow<Show?>

    @Query("SELECT COUNT(*) FROM shows")
    suspend fun count(): Int

    @Upsert
    suspend fun upsertAll(shows: List<Show>)
}