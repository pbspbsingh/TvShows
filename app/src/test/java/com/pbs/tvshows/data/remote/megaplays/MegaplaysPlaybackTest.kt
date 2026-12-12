package com.pbs.tvshows.data.remote.megaplays

import androidx.media3.common.MimeTypes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MegaplaysPlaybackTest {

    @Test
    fun `a single MP4 stream plays directly`() {
        val url = "https://example.test/episode.mp4"
        val stream = resolveMegaplaysPlayback(mapOf("720p" to url), isHls = false)

        assertEquals(url, stream.playbackUrl)
        assertEquals(MimeTypes.VIDEO_MP4, stream.mimeType)
        assertTrue(stream.alternateQualities.isEmpty())
    }

    @Test
    fun `separate HLS streams keep their original URLs and start with the highest quality`() {
        val low = "https://example.test/480.m3u8"
        val high = "https://example.test/720.m3u8"
        val stream = resolveMegaplaysPlayback(mapOf("480p" to low, "720p" to high), isHls = true)

        assertEquals(high, stream.playbackUrl)
        assertEquals(MimeTypes.APPLICATION_M3U8, stream.mimeType)
        assertEquals(listOf("720p", "480p"), stream.alternateQualities.keys.toList())
        assertEquals(listOf(high, low), stream.alternateQualities.values.toList())
    }

    @Test
    fun `duplicate stream URLs do not create a quality override`() {
        val url = "https://example.test/episode.m3u8"
        val stream = resolveMegaplaysPlayback(mapOf("720p" to url, "480p" to url), isHls = true)

        assertEquals(url, stream.playbackUrl)
        assertTrue(stream.alternateQualities.isEmpty())
    }
}
