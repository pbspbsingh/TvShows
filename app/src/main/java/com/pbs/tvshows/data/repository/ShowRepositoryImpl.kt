package com.pbs.tvshows.data.repository

import android.os.SystemClock
import android.util.Log
import androidx.room.withTransaction
import com.pbs.tvshows.data.local.TvShowsDatabase
import com.pbs.tvshows.data.local.dao.ChannelDao
import com.pbs.tvshows.data.local.dao.EpisodeDao
import com.pbs.tvshows.data.local.dao.ShowDao
import com.pbs.tvshows.data.local.dao.SyncMetaDao
import com.pbs.tvshows.data.local.entity.Channel
import com.pbs.tvshows.data.local.entity.Episode
import com.pbs.tvshows.data.local.entity.Show
import com.pbs.tvshows.data.local.entity.SyncMeta
import com.pbs.tvshows.data.remote.CatalogChannel
import com.pbs.tvshows.data.remote.CatalogEpisode
import com.pbs.tvshows.data.remote.CatalogProviderRegistry
import com.pbs.tvshows.data.remote.CatalogShow
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

@Singleton
class ShowRepositoryImpl @Inject constructor(
    private val database: TvShowsDatabase,
    private val channelDao: ChannelDao,
    private val showDao: ShowDao,
    private val episodeDao: EpisodeDao,
    private val syncMetaDao: SyncMetaDao,
    private val catalogRegistry: CatalogProviderRegistry,
) : ShowRepository {

    override fun observeChannels(): Flow<List<Channel>> = channelDao.observeAll()

    override fun observeShows(): Flow<List<Show>> = showDao.observeAll()

    override fun observeShow(showSlug: String): Flow<Show?> = showDao.observeBySlug(showSlug)

    override fun observeEpisodes(showSlug: String): Flow<List<Episode>> = episodeDao.observeByShow(showSlug)

    override suspend fun syncCatalog(force: Boolean) = withContext(Dispatchers.IO) {
        if (!force && !isStale(KEY_CATALOG) && showDao.count() > 0) {
            Log.d(TAG, "Skipping catalog sync because the cached sync timestamp is fresh")
            return@withContext
        }
        val provider = catalogRegistry.activeProvider.value
        val started = SystemClock.elapsedRealtime()
        Log.d(TAG, "Starting catalog sync with ${provider.providerId} (force=$force)")
        val channels = provider.fetchChannels()
        check(channels.isNotEmpty()) { "${provider.providerId} returned no channels" }
        val shows = channels.flatMap { provider.fetchShows(it.slug) }
        check(shows.isNotEmpty()) { "${provider.providerId} returned no shows" }
        database.withTransaction {
            channelDao.upsertAll(channels.map { it.toEntity() })
            showDao.upsertAll(shows.map { it.toEntity() })
            syncMetaDao.upsert(SyncMeta(KEY_CATALOG, System.currentTimeMillis()))
        }
        val elapsed = SystemClock.elapsedRealtime() - started
        Log.d(
            TAG,
            "Catalog sync completed in ${elapsed}ms with ${channels.size} channels and ${shows.size} show upserts",
        )
    }

    override suspend fun syncEpisodes(showSlug: String, force: Boolean) = withContext(Dispatchers.IO) {
        val key = "$KEY_EPISODES_PREFIX$showSlug"
        if (!force && !isStale(key) && episodeDao.countByShow(showSlug) > 0) {
            Log.d(
                TAG,
                "Skipping episode sync for $showSlug because the cached sync timestamp is fresh",
            )
            return@withContext
        }
        val provider = catalogRegistry.activeProvider.value
        val started = SystemClock.elapsedRealtime()
        Log.d(
            TAG,
            "Starting episode sync for $showSlug with ${provider.providerId} (force=$force)",
        )
        var episodesWritten = 0
        for (page in 1..MAX_PAGES) {
            val result = provider.fetchEpisodes(showSlug, page)
            if (result.items.isNotEmpty()) {
                episodeDao.upsertAll(result.items.map { it.toEntity() })
                episodesWritten += result.items.size
            }
            if (!result.hasNext) break
            if (page == MAX_PAGES) {
                Log.w(
                    TAG,
                    "Episode pagination limit reached for $showSlug ($MAX_PAGES pages)",
                )
            }
        }
        if (episodesWritten == 0) {
            Log.w(TAG, "Episode sync for $showSlug returned no episodes")
            return@withContext
        }
        syncMetaDao.upsert(SyncMeta(key, System.currentTimeMillis()))
        val elapsed = SystemClock.elapsedRealtime() - started
        Log.d(
            TAG,
            "Episode sync for $showSlug completed in ${elapsed}ms with $episodesWritten episode upserts",
        )
    }

    private suspend fun isStale(key: String): Boolean {
        val lastSync = syncMetaDao.getLastSyncedAt(key) ?: return true
        return System.currentTimeMillis() - lastSync > ShowRepository.SYNC_TTL_MILLIS
    }

    private fun CatalogChannel.toEntity() = Channel(slug, name, logoUrl)

    private fun CatalogShow.toEntity() = Show(slug, channelSlug, title, thumbnailUrl, latestAirDate)

    private fun CatalogEpisode.toEntity() = Episode(episodeUrl, showSlug, airDate, thumbnailUrl, partCount)

    private companion object {
        const val TAG = "CatalogSync"
        const val KEY_CATALOG = "catalog"
        const val KEY_EPISODES_PREFIX = "episodes:"

        /** Safety cap so a provider that never exhausts pagination can't loop forever. */
        const val MAX_PAGES = 50
    }
}
