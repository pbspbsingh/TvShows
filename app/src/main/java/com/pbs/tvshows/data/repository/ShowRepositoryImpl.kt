package com.pbs.tvshows.data.repository

import com.pbs.tvshows.data.local.dao.ChannelDao
import com.pbs.tvshows.data.local.dao.EpisodeDao
import com.pbs.tvshows.data.local.dao.ShowDao
import com.pbs.tvshows.data.local.dao.SyncMetaDao
import com.pbs.tvshows.data.local.entity.Channel
import com.pbs.tvshows.data.local.entity.Episode
import com.pbs.tvshows.data.local.entity.Show
import com.pbs.tvshows.data.local.entity.SyncMeta
import com.pbs.tvshows.data.remote.CatalogChannel
import com.pbs.tvshows.data.remote.CatalogDataSource
import com.pbs.tvshows.data.remote.CatalogEpisode
import com.pbs.tvshows.data.remote.CatalogProviderRegistry
import com.pbs.tvshows.data.remote.CatalogShow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShowRepositoryImpl @Inject constructor(
    private val channelDao: ChannelDao,
    private val showDao: ShowDao,
    private val episodeDao: EpisodeDao,
    private val syncMetaDao: SyncMetaDao,
    private val catalogRegistry: CatalogProviderRegistry,
) : ShowRepository {

    override fun observeChannels(): Flow<List<Channel>> = channelDao.observeAll()

    override fun observeShows(): Flow<List<Show>> = showDao.observeAll()

    override fun observeShow(showSlug: String): Flow<Show?> = showDao.observeBySlug(showSlug)

    override fun observeEpisodes(showSlug: String): Flow<List<Episode>> =
        episodeDao.observeByShow(showSlug)

    override suspend fun syncCatalog(force: Boolean) = withContext(Dispatchers.IO) {
        if (!force && !isStale(KEY_CATALOG)) return@withContext
        val provider = catalogRegistry.activeProvider.value
        val channels = provider.fetchChannels()
        channelDao.upsertAll(channels.map { it.toEntity() })
        channels.forEach { channel ->
            var page = 1
            while (page <= MAX_PAGES) {
                val shows = provider.fetchShows(channel.slug, page)
                if (shows.isEmpty()) break
                showDao.upsertAll(shows.map { it.toEntity() })
                page++
            }
        }
        syncMetaDao.upsert(SyncMeta(KEY_CATALOG, System.currentTimeMillis()))
    }

    override suspend fun syncEpisodes(showSlug: String, force: Boolean) =
        withContext(Dispatchers.IO) {
            val key = "$KEY_EPISODES_PREFIX$showSlug"
            if (!force && !isStale(key)) return@withContext
            val provider = catalogRegistry.activeProvider.value
            var page = 1
            while (page <= MAX_PAGES) {
                val episodes = provider.fetchEpisodes(showSlug, page)
                if (episodes.isEmpty()) break
                episodeDao.upsertAll(episodes.map { it.toEntity() })
                page++
            }
            syncMetaDao.upsert(SyncMeta(key, System.currentTimeMillis()))
        }

    private suspend fun isStale(key: String): Boolean {
        val lastSync = syncMetaDao.getLastSyncedAt(key) ?: return true
        return System.currentTimeMillis() - lastSync > ShowRepository.SYNC_TTL_MILLIS
    }

    private fun CatalogChannel.toEntity() = Channel(slug, name, logoUrl)

    private fun CatalogShow.toEntity() =
        Show(slug, channelSlug, title, thumbnailUrl, latestAirDate)

    private fun CatalogEpisode.toEntity() =
        Episode(episodeUrl, showSlug, airDate, thumbnailUrl, partCount)

    private companion object {
        const val KEY_CATALOG = "catalog"
        const val KEY_EPISODES_PREFIX = "episodes:"

        /** Safety cap so a provider that never exhausts pagination can't loop forever. */
        const val MAX_PAGES = 50
    }
}