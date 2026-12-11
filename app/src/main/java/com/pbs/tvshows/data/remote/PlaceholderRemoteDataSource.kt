package com.pbs.tvshows.data.remote

import com.pbs.tvshows.data.local.entity.Episode
import com.pbs.tvshows.data.local.entity.Show
import javax.inject.Inject

/**
 * Temporary no-op implementation so the app runs before the real remote data
 * source lands. Replace the binding in [com.pbs.tvshows.di.AppModule] with
 * the real implementation once available.
 */
class PlaceholderRemoteDataSource @Inject constructor() : ShowRemoteDataSource {
    override suspend fun fetchShows(): List<Show> = emptyList()
    override suspend fun fetchEpisodes(showId: Long): List<Episode> = emptyList()
}