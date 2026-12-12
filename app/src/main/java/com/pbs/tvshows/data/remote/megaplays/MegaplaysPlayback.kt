package com.pbs.tvshows.data.remote.megaplays

import androidx.media3.common.MimeTypes
import com.pbs.tvshows.data.remote.ResolvedStream

internal fun resolveMegaplaysPlayback(qualities: Map<String, String>, isHls: Boolean): ResolvedStream {
    check(qualities.isNotEmpty()) { "No playable streams are available for this episode" }
    val streams = qualities.entries.sortedByDescending { it.key.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        .distinctBy { it.value }
    return ResolvedStream(
        playbackUrl = streams.first().value,
        mimeType = if (isHls) MimeTypes.APPLICATION_M3U8 else MimeTypes.VIDEO_MP4,
        alternateQualities = if (streams.size > 1) streams.associate { it.toPair() } else emptyMap(),
    )
}
