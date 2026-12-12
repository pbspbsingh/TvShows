package com.pbs.tvshows.data.remote.yodesi

import android.util.Log
import com.pbs.tvshows.data.remote.CatalogChannel
import com.pbs.tvshows.data.remote.CatalogDataSource
import com.pbs.tvshows.data.remote.CatalogEpisode
import com.pbs.tvshows.data.remote.CatalogPage
import com.pbs.tvshows.data.remote.CatalogShow
import com.pbs.tvshows.data.remote.net.DohHttpClient
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/** Scrapes yodesi.com.co for the Channel → Show → Episode hierarchy. */
@Singleton
class YodesiCatalogDataSource @Inject constructor() : CatalogDataSource {

    override val providerId = "yodesi"

    private val http: OkHttpClient = DohHttpClient.newClient("yodesi-catalog")

    override suspend fun fetchChannels(): List<CatalogChannel> {
        val channels = YodesiCatalogParser.channels(fetchPage("$BASE_URL/"))
        if (channels.isEmpty()) {
            Log.w(TAG, "No channels parsed from homepage")
        } else {
            Log.d(TAG, "Parsed ${channels.size} channels")
        }
        return channels
    }

    override suspend fun fetchShows(channelSlug: String): List<CatalogShow> {
        // The show rail is on the first page. Channel pagination is for episodes.
        val url = "$BASE_URL/channel/$channelSlug/"
        val shows = YodesiCatalogParser.shows(fetchPage(url), channelSlug)
        Log.d(TAG, "Channel $channelSlug parsed ${shows.size} shows")
        return shows
    }

    override suspend fun fetchEpisodes(showSlug: String, page: Int): CatalogPage<CatalogEpisode> {
        val showUrl = "$BASE_URL/category/$showSlug/"
        val url = if (page == 1) showUrl else "${showUrl}page/$page/"
        val result = YodesiCatalogParser.episodes(fetchPage(url), showSlug)
        Log.d(TAG, "Show $showSlug page $page parsed ${result.items.size} episodes (hasNext=${result.hasNext})")
        return result
    }

    private fun fetchPage(url: String): Document {
        val request = Request.Builder().url(url).build()
        Log.d(TAG, "GET ${request.url.encodedPath}")
        return http.newCall(request).execute().use { response ->
            Log.d(TAG, "HTTP ${response.code} for ${request.url.encodedPath}")
            if (!response.isSuccessful) error("HTTP ${response.code} for $url")
            Jsoup.parse(response.body.string(), response.request.url.toString())
        }
    }

    private companion object {
        const val BASE_URL = "https://yodesi.com.co"
        const val TAG = "YodesiCatalog"
    }
}
