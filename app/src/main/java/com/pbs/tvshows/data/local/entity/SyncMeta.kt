package com.pbs.tvshows.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Freshness markers for background syncs. Kept separate from the catalog
 * entities so provider upserts can never clobber sync timestamps.
 */
@Entity(tableName = "sync_meta")
data class SyncMeta(
    /** `"catalog"` or `"episodes:<showSlug>"`. */
    @PrimaryKey val key: String,
    /** Epoch millis of the last successful sync. */
    val lastSyncedAt: Long,
)
