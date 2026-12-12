package com.pbs.tvshows.data.remote.yodesi

import android.util.Log
import com.pbs.tvshows.data.remote.CatalogChannel
import com.pbs.tvshows.data.remote.CatalogDataSource
import com.pbs.tvshows.data.remote.CatalogEpisode
import com.pbs.tvshows.data.remote.CatalogPage
import com.pbs.tvshows.data.remote.CatalogShow
import com.pbs.tvshows.data.remote.net.DohHttpClient
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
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
        val doc = http.get("$BASE_URL/").parse()
        val cards = doc.select(CHANNEL_SELECTOR)
        val channels = cards.mapNotNull { ch ->
            val href = ch.attr("href") // /channel/<slug>/
            val slug = href.removePrefix("/channel/").removeSuffix("/")
            if (slug.isBlank()) return@mapNotNull null
            val name = ch.selectFirst("strong")?.text()?.trim() ?: return@mapNotNull null
            val logo = ch.selectFirst("img[src]")?.absUrl("src")?.takeIf { it.isNotEmpty() }
            CatalogChannel(
                slug = slug,
                name = name,
                logoUrl = logo,
            )
        }
        val summary =
            "Channel selector '$CHANNEL_SELECTOR' matched ${cards.size} cards and parsed ${channels.size} channels"
        if (channels.isEmpty()) Log.w(TAG, summary) else Log.d(TAG, summary)
        return channels
    }

    override suspend fun fetchShows(channelSlug: String): List<CatalogShow> {
        // The show rail is on the first page. Channel pagination is for episodes.
        val url = "$BASE_URL/channel/$channelSlug/"
        val doc = http.get(url).parse()
        val cards = doc.select("article.rm-show")
        val shows = cards.mapNotNull { show ->
            val slug = show.selectFirst("a.rm-show-media")?.attr("href")
                ?.removePrefix("/category/")?.removeSuffix("/")
                ?: return@mapNotNull null
            val title = show.selectFirst("h3.rm-show-title")?.text()?.trim()
                ?: return@mapNotNull null
            val thumbnail = show.selectFirst("img[src]")?.absUrl("src")?.takeIf { it.isNotEmpty() }
            // "Latest 11 Dec 2026" lives in the meta line's second span
            val latestDate = show.select("p.rm-show-meta span")
                .map { it.text() }
                .firstOrNull { it.startsWith("Latest ") }
                ?.removePrefix("Latest ")?.trim()
            CatalogShow(
                slug = slug,
                title = title,
                channelSlug = channelSlug,
                thumbnailUrl = thumbnail,
                latestAirDate = latestDate?.let { parseDate(it) },
            )
        }
        Log.d(
            TAG,
            "Channel $channelSlug matched ${cards.size} cards and parsed ${shows.size} shows",
        )
        return shows
    }

    override suspend fun fetchEpisodes(showSlug: String, page: Int): CatalogPage<CatalogEpisode> {
        val url =
            if (page ==
                1
            ) {
                "$BASE_URL/category/$showSlug/"
            } else {
                "$BASE_URL/category/$showSlug/page/$page/"
            }
        val doc = http.get(url).parse()
        val episodes = doc.select(".rm-latest article.rm-ep:not(.is-article)").mapNotNull { ep ->
            val episodeUrl = ep.selectFirst("a.rm-ep-media[href]")?.absUrl("href")
                ?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val airDate = ep.selectFirst("time.rm-airdate")?.attr("datetime")
            val thumbnail = ep.selectFirst("img[src]")?.absUrl("src")?.takeIf { it.isNotEmpty() }
            CatalogEpisode(
                episodeUrl = episodeUrl,
                showSlug = showSlug,
                airDate = airDate,
                thumbnailUrl = thumbnail,
                partCount = 1,
            )
        }
        val hasNext = doc.selectFirst(".rm-latest a[rel=next][href]") != null ||
            doc.selectFirst("head link[rel=next][href]") != null
        Log.d(TAG, "Show $showSlug page $page parsed ${episodes.size} episodes (hasNext=$hasNext)")
        return CatalogPage(episodes, hasNext)
    }

    private fun OkHttpClient.get(url: String): String {
        val request = Request.Builder()
            .url(url)
            .build()
        Log.d(TAG, "GET ${request.url.encodedPath}")
        return newCall(request).execute().use { response ->
            Log.d(TAG, "HTTP ${response.code} for ${request.url.encodedPath}")
            if (!response.isSuccessful) error("HTTP ${response.code} for $url")
            response.body.string()
        }
    }

    private fun String.parse(): Document = Jsoup.parse(this, BASE_URL)

    private fun parseDate(displayDate: String): String? {
        // "11 Dec 2026" → "2026-12-11"
        return try {
            val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
            LocalDate.parse(displayDate, formatter).toString()
        } catch (e: Exception) {
            null
        }
    }

    private companion object {
        const val BASE_URL = "https://yodesi.com.co"
        const val TAG = "YodesiCatalog"
        const val CHANNEL_SELECTOR = "a.dp-ch[href^=/channel/], a.rm-ch[href^=/channel/]"
    }
}
