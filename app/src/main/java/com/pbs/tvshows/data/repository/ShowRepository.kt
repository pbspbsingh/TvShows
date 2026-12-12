package com.pbs.tvshows.data.repository

import com.pbs.tvshows.data.local.entity.Channel
import com.pbs.tvshows.data.local.entity.Episode
import com.pbs.tvshows.data.local.entity.Show
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for catalog data. Reads come from the Room cache;
 * sync* methods scrape the active catalog provider and update the cache.
 *
 * Sync policy: network work happens only when the last successful sync is
 * older than [SYNC_TTL_MILLIS], or when [force] is set. All network calls run
 * on [kotlinx.coroutines.Dispatchers.IO]; failures are thrown so callers can
 * surface them in the UI.
 */
interface ShowRepository {

    fun observeChannels(): Flow<List<Channel>>

    fun observeShows(): Flow<List<Show>>

    fun observeShow(showSlug: String): Flow<Show?>

    fun observeEpisodes(showSlug: String): Flow<List<Episode>>

    /** Channels + all shows. Skips network when fresh unless [force]. */
    suspend fun syncCatalog(force: Boolean = false)

    /** Episodes for one show. Skips network when fresh unless [force]. */
    suspend fun syncEpisodes(showSlug: String, force: Boolean = false)

    companion object {
        /** 24 hours. */
        const val SYNC_TTL_MILLIS = 24L * 60 * 60 * 1000
    }
}
