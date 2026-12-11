package com.pbs.tvshows.data.repository

import com.pbs.tvshows.data.local.entity.Episode
import com.pbs.tvshows.data.local.entity.Show
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for show data. Reads come from the Room cache;
 * [refresh] pulls from the remote data source and updates the cache.
 */
interface ShowRepository {
    fun observeShows(): Flow<List<Show>>
    fun observeShow(showId: Long): Flow<Show?>
    fun observeEpisodes(showId: Long): Flow<List<Episode>>
    suspend fun getEpisode(episodeId: Long): Episode?
    suspend fun refresh()
}