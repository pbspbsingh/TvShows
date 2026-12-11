package com.pbs.tvshows.data.remote

import com.pbs.tvshows.data.local.entity.Episode
import com.pbs.tvshows.data.local.entity.Show

/**
 * Contract for fetching show/episode metadata from a remote source.
 *
 * The real implementation (network client, DTO mapping, etc.) is being
 * developed separately; [com.pbs.tvshows.data.repository.ShowRepositoryImpl]
 * consumes this interface and persists the results into the Room cache.
 */
interface ShowRemoteDataSource {
    suspend fun fetchShows(): List<Show>
    suspend fun fetchEpisodes(showId: Long): List<Episode>
}
