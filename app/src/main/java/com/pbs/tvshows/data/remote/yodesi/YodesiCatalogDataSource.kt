package com.pbs.tvshows.data.remote.yodesi

import com.pbs.tvshows.data.remote.CatalogChannel
import com.pbs.tvshows.data.remote.CatalogDataSource
import com.pbs.tvshows.data.remote.CatalogEpisode
import com.pbs.tvshows.data.remote.CatalogShow
import com.pbs.tvshows.data.remote.net.DohHttpClient
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/** Scrapes yodesi.com.co for the Channel → Show → Episode hierarchy. */
@Singleton
class YodesiCatalogDataSource @Inject constructor() : CatalogDataSource {

    override val providerId = "yodesi"

    private val http: OkHttpClient = DohHttpClient.newClient("yodesi-catalog")
    private val baseUrl = "https://yodesi.com.co"
    private val userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/150.0.0.0 Safari/537.36"

    override suspend fun fetchChannels(): List<CatalogChannel> {
        val doc = http.get("$baseUrl/").parse()
        return doc.select("a.rm-ch").mapNotNull { ch ->
            val href = ch.attr("href") // /channel/<slug>/
            val slug = href.removePrefix("/channel/").removeSuffix("/")
            if (slug.isBlank()) return@mapNotNull null
            val name = ch.selectFirst("strong")?.text()?.trim() ?: return@mapNotNull null
            val logo = ch.selectFirst("img.rm-ch-logo img, .rm-ch-logo img")?.attr("src")
            CatalogChannel(
                slug = slug,
                name = name,
                logoUrl = logo?.let { "$baseUrl$it" },
            )
        }
    }

    override suspend fun fetchShows(channelSlug: String, page: Int): List<CatalogShow> {
        val url = if (page == 1) "$baseUrl/channel/$channelSlug/" else "$baseUrl/channel/$channelSlug/page/$page/"
        val doc = http.get(url).parse()
        return doc.select("article.rm-show").mapNotNull { show ->
            val slug = show.selectFirst("a.rm-show-media")?.attr("href")
                ?.removePrefix("/category/")?.removeSuffix("/")
                ?: return@mapNotNull null
            val title = show.selectFirst("h3.rm-show-title")?.text()?.trim()
                ?: return@mapNotNull null
            val thumbnail = show.selectFirst("img")?.attr("src")
            // "Latest 11 Dec 2026" lives in the meta line's second span
            val latestDate = show.select("p.rm-show-meta span")
                .map { it.text() }
                .firstOrNull { it.startsWith("Latest ") }
                ?.removePrefix("Latest ")?.trim()
            CatalogShow(
                slug = slug,
                title = title,
                channelSlug = channelSlug,
                thumbnailUrl = thumbnail?.let { "$baseUrl$it" },
                latestAirDate = latestDate?.let { parseDate(it) },
            )
        }
    }

    override suspend fun fetchEpisodes(showSlug: String, page: Int): List<CatalogEpisode> {
        val url = if (page == 1) "$baseUrl/category/$showSlug/" else "$baseUrl/category/$showSlug/page/$page/"
        val doc = http.get(url).parse()
        return doc.select("article.rm-ep").mapNotNull { ep ->
            val href = ep.selectFirst("a.rm-ep-media")?.attr("href") // /<slug>/<id>/
                ?: return@mapNotNull null
            val airDate = ep.selectFirst("time.rm-airdate")?.attr("datetime")
            val thumbnail = ep.selectFirst("img")?.attr("src")
            // Article cards (rm-ep is-article) are read articles, not episodes.
            if (ep.hasClass("is-article")) return@mapNotNull null
            CatalogEpisode(
                episodeUrl = "$baseUrl${href.removePrefix("/")}",
                showSlug = showSlug,
                airDate = airDate,
                thumbnailUrl = thumbnail?.let { "$baseUrl$it" },
                partCount = 1,
            )
        }
    }

    private fun OkHttpClient.get(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .build()
        return newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code} for $url")
            response.body?.string() ?: error("Empty body for $url")
        }
    }

    private fun String.parse(): Document = Jsoup.parse(this, baseUrl)

    private fun parseDate(displayDate: String): String? {
        // "11 Dec 2026" → "2026-12-11"
        return try {
            val formatter = DateTimeFormatter.ofPattern("d MMM yyyy")
            LocalDate.parse(displayDate, formatter).toString()
        } catch (e: Exception) {
            null
        }
    }
}