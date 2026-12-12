package com.pbs.tvshows.data.remote.megaplays

import android.os.SystemClock
import android.util.Log
import com.pbs.tvshows.data.remote.ResolvedStream
import com.pbs.tvshows.data.remote.StreamResolver
import com.pbs.tvshows.data.remote.net.DohHttpClient
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.jsoup.Jsoup

/** Resolves episodes via the Megaplays embed player. */
@Singleton
class MegaplaysStreamResolver @Inject constructor() : StreamResolver {

    override val providerId = "megaplays"

    private val http: OkHttpClient = DohHttpClient.newClient("megaplays-resolver")

    override suspend fun resolve(episodeUrl: String, part: Int): ResolvedStream {
        val episodeHtml = http.get(episodeUrl, "Episode page")
        val embedUrl = extractEmbedUrl(episodeHtml, part)
            ?: error("No playback embed found for this episode")
        val embedHtml = http.get(embedUrl, "Embed page")
        val requestToken = REQUEST_TOKEN.find(embedHtml)?.groupValues?.get(1)
            ?: error("The playback embed did not provide a stream lookup token")

        val response = fetchQualities(embedUrl, requestToken)
        val isHls = response.optBoolean("hls")
        val tokens = response.optJSONObject("qualities")
            ?: error("The playback provider did not return any stream URLs")
        val hasEmbedToken = EMBED_TOKEN.find(embedHtml)?.groupValues?.get(1).orEmpty().isNotBlank()
        val endpoint = if (isHls || hasEmbedToken) PROXY_URL else VOD_URL
        val urls = tokens.keys().asSequence().mapNotNull { label ->
            val token = tokens.optString(label).takeIf { it.isNotBlank() && !tokens.isNull(label) }
                ?: return@mapNotNull null
            label to endpoint.newBuilder().addQueryParameter("t", token).build().toString()
        }.toMap()
        Log.d(TAG, "Part $part returned ${urls.size} stream URLs (hls=$isHls)")
        return resolveMegaplaysPlayback(urls, isHls)
    }

    private fun extractEmbedUrl(html: String, part: Int): String? {
        val iframe = Jsoup.parse(html).selectFirst("iframe[src*='megaplays']") ?: return null
        val src = iframe.attr("src")
        return if (part == 1) src else src.replace(Regex("part=\\d+"), "part=$part")
    }

    private suspend fun fetchQualities(embedUrl: String, token: String): JSONObject {
        val url = PROXY_URL.newBuilder()
            .addQueryParameter("action", "qualities")
            .addQueryParameter("rt", token)
            .build().toString()
        var attempt = 1
        while (true) {
            try {
                return JSONObject(http.get(url, "Stream lookup", referer = embedUrl))
            } catch (failure: HttpFailure) {
                if (failure.status !in 502..504) throw failure
                if (attempt == MAX_LOOKUP_ATTEMPTS) {
                    throw IOException("The playback provider could not load this episode. Try again shortly.", failure)
                }
                attempt++
                Log.d(TAG, "Retrying stream lookup after HTTP ${failure.status} (attempt $attempt)")
                delay(LOOKUP_RETRY_DELAY_MS)
            }
        }
    }

    private fun OkHttpClient.get(url: String, stage: String, referer: String? = null): String {
        val request = Request.Builder()
            .url(url)
            .apply { if (referer != null) header("Referer", referer) }
            .build()
        val started = SystemClock.elapsedRealtime()
        Log.d(TAG, "$stage request started (${request.url.host})")
        return newCall(request).execute().use { response ->
            val elapsed = SystemClock.elapsedRealtime() - started
            Log.d(TAG, "$stage response HTTP ${response.code} in ${elapsed}ms")
            if (!response.isSuccessful) throw HttpFailure(stage, response.code)
            response.body.string()
        }
    }

    private class HttpFailure(stage: String, val status: Int) : IOException("$stage request failed (HTTP $status)")

    private companion object {
        const val TAG = "StreamResolver"
        const val MAX_LOOKUP_ATTEMPTS = 4
        const val LOOKUP_RETRY_DELAY_MS = 1_500L
        val PROXY_URL = "https://proxy.megaplays.se/".toHttpUrl()
        val VOD_URL = "https://vod.megaplays.se/".toHttpUrl()
        val REQUEST_TOKEN = """var RT\s*=\s*"([^"]+)";""".toRegex()
        val EMBED_TOKEN = """var TOKEN\s*=\s*"([^"]+)";""".toRegex()
    }
}
