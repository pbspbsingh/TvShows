package com.pbs.tvshows.data.repository

import com.pbs.tvshows.data.local.dao.EpisodeDao
import com.pbs.tvshows.data.local.dao.ShowDao
import com.pbs.tvshows.data.local.entity.Episode
import com.pbs.tvshows.data.local.entity.Show
import com.pbs.tvshows.data.remote.ShowRemoteDataSource
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShowRepositoryImpl @Inject constructor(
    private val showDao: ShowDao,
    private val episodeDao: EpisodeDao,
    private val remoteDataSource: ShowRemoteDataSource,
) : ShowRepository {

    override fun observeShows(): Flow<List<Show>> = showDao.observeAll()

    override fun observeShow(showId: Long): Flow<Show?> = showDao.observeById(showId)

    override fun observeEpisodes(showId: Long): Flow<List<Episode>> =
        episodeDao.observeByShow(showId)

    override suspend fun getEpisode(episodeId: Long): Episode? = episodeDao.getById(episodeId)

    override suspend fun refresh() {
        val shows = remoteDataSource.fetchShows()
        if (shows.isEmpty()) return
        showDao.upsertAll(shows)
        shows.forEach { show ->
            episodeDao.upsertAll(remoteDataSource.fetchEpisodes(show.id))
        }
    }
}