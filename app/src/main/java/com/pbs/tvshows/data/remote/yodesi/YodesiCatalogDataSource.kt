package com.pbs.tvshows.data.remote.yodesi

import com.pbs.tvshows.data.remote.CatalogChannel
import com.pbs.tvshows.data.remote.CatalogDataSource
import com.pbs.tvshows.data.remote.CatalogEpisode
import com.pbs.tvshows.data.remote.CatalogShow
import com.pbs.tvshows.data.remote.net.DohHttpClient
import okhttp3.OkHttpClient
import okhttp3.Request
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
        val html = http.get("$baseUrl/")
        // Channels appear in "More Channels" section: <a class="rm-ch" href="/channel/<slug>"><span class="rm-ch-logo"><img src="..."></span><span class="rm-ch-text"><strong>Name</strong>
        val channelPattern = """<a class="rm-ch" href="/channel/([^"]+)"[^>]*><span class="rm-ch-logo"><img src="([^"]+)".*?<strong>([^<]+)</strong>""".toRegex(RegexOption.DOT_MATCHES_ALL)
        return channelPattern.findAll(html).map { match ->
            val (slug, logo, name) = match.destructured
            CatalogChannel(
                slug = slug,
                name = name.trim(),
                logoUrl = "$baseUrl$logo",
            )
        }.toList()
    }

    override suspend fun fetchShows(channelSlug: String, page: Int): List<CatalogShow> {
        val url = if (page == 1) "$baseUrl/channel/$channelSlug/" else "$baseUrl/channel/$channelSlug/page/$page/"
        val html = http.get(url)
        // Shows: <article class="rm-show"><a class="rm-show-media" href="/category/<slug>" tabindex="-1" aria-hidden="true"><img src="...">...<h3 class="rm-show-title"><a href="/category/<slug>">Title</a></h3>...Latest <date>
        val showPattern = """<article class="rm-show"><a class="rm-show-media" href="/category/([^"]+)"[^>]*><img src="([^"]+)".*?<h3 class="rm-show-title"><a href="/category/[^"]+">([^<]+)</a></h3>.*?Latest (\d+ [A-Z][a-z]+ \d{4})</span>""".toRegex(RegexOption.DOT_MATCHES_ALL)
        return showPattern.findAll(html).map { match ->
            val (slug, thumbnail, title, latestDate) = match.destructured
            CatalogShow(
                slug = slug,
                title = title.trim(),
                channelSlug = channelSlug,
                thumbnailUrl = "$baseUrl$thumbnail",
                latestAirDate = parseDate(latestDate.trim()),
            )
        }.toList()
    }

    override suspend fun fetchEpisodes(showSlug: String, page: Int): List<CatalogEpisode> {
        val url = if (page == 1) "$baseUrl/category/$showSlug/" else "$baseUrl/category/$showSlug/page/$page/"
        val html = http.get(url)
        // Episodes: <article class="rm-ep"...><a class="rm-ep-media" href="/<slug>/<id>/"><img src="...">...<time class="rm-airdate" datetime="YYYY-MM-DD">
        val episodePattern = """<article class="rm-ep"[^>]*><a class="rm-ep-media" href="/([^"]+)/([a-f0-9]{16,})/"[^>]*><img src="([^"]+)".*?<time class="rm-airdate" datetime="([^"]+)">""".toRegex(RegexOption.DOT_MATCHES_ALL)
        return episodePattern.findAll(html).map { match ->
            val (slugPath, id, thumbnail, airDate) = match.destructured
            CatalogEpisode(
                episodeUrl = "$baseUrl/$slugPath/$id/",
                showSlug = showSlug,
                airDate = airDate,
                thumbnailUrl = "$baseUrl$thumbnail",
                partCount = 1,
            )
        }.toList()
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
