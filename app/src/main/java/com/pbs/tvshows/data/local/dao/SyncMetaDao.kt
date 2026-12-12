package com.pbs.tvshows.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.pbs.tvshows.data.local.entity.SyncMeta

@Dao
interface SyncMetaDao {

    @Query("SELECT lastSyncedAt FROM sync_meta WHERE `key` = :key")
    suspend fun getLastSyncedAt(key: String): Long?

    @Upsert
    suspend fun upsert(meta: SyncMeta)
}
