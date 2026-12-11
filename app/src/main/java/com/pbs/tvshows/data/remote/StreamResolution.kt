package com.pbs.tvshows.data.remote

/** One quality rendition (e.g. `{"720p": "<token>"}`). [playlistUrl] is absolute for master playlists. */
data class QualityRendition(
    val label: String,
    val playlistUrl: String,
    val bandwidthBps: Long,
    val widthPx: Int,
    val heightPx: Int,
)

/** [playbackUrl] is a synthesized master (ABR) when [isAbrMaster], else a direct variant playlist. */
data class ResolvedStream(
    val playbackUrl: String,
    val qualities: List<QualityRendition>,
    val isAbrMaster: Boolean,
)
