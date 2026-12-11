package com.pbs.tvshows.data.remote.megaplays

import com.pbs.tvshows.data.remote.MasterPlaylistRegistry
import com.pbs.tvshows.data.remote.QualityRendition
import com.pbs.tvshows.data.remote.ResolvedStream
import com.pbs.tvshows.data.remote.StreamResolver
import com.pbs.tvshows.data.remote.net.DohHttpClient
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/** Resolves episodes via hindi.megaplays.se embed backend. */
@Singleton
class MegaplaysStreamResolver @Inject constructor(
    private val registry: MasterPlaylistRegistry,
) : StreamResolver {

    override val providerId = "megaplays"

    private val http: OkHttpClient = DohHttpClient.newClient("megaplays-resolver")
    private val userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/150.0.0.0 Safari/537.36"

    override suspend fun resolve(episodeUrl: String, part: Int): ResolvedStream {
        // 1. Fetch episode page, extract embed iframe
        val episodeHtml = http.get(episodeUrl)
        val embedUrl = extractEmbedUrl(episodeHtml, part)
            ?: error("No embed iframe found in $episodeUrl")

        // 2. Fetch embed page, extract RT token
        val embedHtml = http.get(embedUrl)
        val rt = extractRtToken(embedHtml)
            ?: error("No RT token found in $embedUrl")

        // 3. Fetch qualities (referer-gated)
        val qualitiesJson = http.getQualities(embedUrl, rt)
        val qualities = parseQualities(qualitiesJson)

        // 4. Build master playlist (≥2) or return direct (1)
        return if (qualities.size >= 2) {
            val masterPlaylist = buildMasterPlaylist(qualities)
            val key = episodeUrl.hashCode().toString()
            val playbackUrl = registry.register(key, masterPlaylist)
            ResolvedStream(
                playbackUrl = playbackUrl,
                qualities = qualities,
                isAbrMaster = true,
            )
        } else {
            val rendition = qualities.first()
            ResolvedStream(
                playbackUrl = rendition.playlistUrl,
                qualities = qualities,
                isAbrMaster = false,
            )
        }
    }

    private fun extractEmbedUrl(html: String, part: Int): String? {
        // <iframe src="https://hindi.megaplays.se/embed.php?slug=<slug>&part=<part>&ap=1">
        val pattern = """<iframe src="(https://hindi\.megaplays\.se/embed\.php\?[^"]+)"""".toRegex()
        val match = pattern.find(html) ?: return null
        val baseUrl = match.groupValues[1].replace("&amp;", "&")
        // Replace part parameter if needed
        return if (part == 1) baseUrl else baseUrl.replace(Regex("part=\\d+"), "part=$part")
    }

    private fun extractRtToken(html: String): String? {
        // var RT = "20d5hbHtw7VW5xMR9xEPi8WOU094jpCmWz9ruL5se_XDYDeXiF8zvIU9YO5e2A";
        val pattern = """var RT = "([^"]+)";""".toRegex()
        return pattern.find(html)?.groupValues?.get(1)
    }

    private fun OkHttpClient.getQualities(embedUrl: String, rt: String): String {
        val url = "https://proxy.megaplays.se/?action=qualities&rt=$rt"
        val request = Request.Builder()
            .url(url)
            .header("Referer", embedUrl)
            .header("User-Agent", userAgent)
            .build()
        return newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Qualities fetch failed: ${response.code}")
            response.body?.string() ?: error("Empty qualities response")
        }
    }

    private fun parseQualities(json: String): List<QualityRendition> {
        val obj = JSONObject(json)
        val qualitiesObj = obj.getJSONObject("qualities")
        val keys = qualitiesObj.keys()
        val result = mutableListOf<QualityRendition>()
        while (keys.hasNext()) {
            val label = keys.next()
            val token = qualitiesObj.getString(label)
            val (width, height) = parseResolution(label)
            result.add(
                QualityRendition(
                    label = label,
                    playlistUrl = "https://proxy.megaplays.se/?t=$token",
                    bandwidthBps = estimateBandwidth(height),
                    widthPx = width,
                    heightPx = height,
                )
            )
        }
        return result
    }

    private fun parseResolution(label: String): Pair<Int, Int> {
        // "720p" → (1280, 720), "480p" → (854, 480), "1080p" → (1920, 1080)
        return when (label) {
            "360p" -> 640 to 360
            "480p" -> 854 to 480
            "720p" -> 1280 to 720
            "1080p" -> 1920 to 1080
            else -> 1280 to 720 // fallback
        }
    }

    private fun estimateBandwidth(heightPx: Int): Long {
        // Rough estimates: 360p ≈ 0.5 Mbps, 480p ≈ 1 Mbps, 720p ≈ 2 Mbps, 1080p ≈ 5 Mbps
        return when (heightPx) {
            360 -> 500_000L
            480 -> 1_000_000L
            720 -> 2_000_000L
            1080 -> 5_000_000L
            else -> 2_000_000L
        }
    }

    private fun buildMasterPlaylist(qualities: List<QualityRendition>): String = buildString {
        append("#EXTM3U\n")
        qualities.sortedByDescending { it.heightPx }.forEach { rendition ->
            append("#EXT-X-STREAM-INF:BANDWIDTH=${rendition.bandwidthBps},RESOLUTION=${rendition.widthPx}x${rendition.heightPx}\n")
            append("${rendition.playlistUrl}\n")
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
}
