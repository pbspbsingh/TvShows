package com.pbs.tvshows.data.remote

data class ResolvedStream(
    val playbackUrl: String,
    val mimeType: String,
    val alternateQualities: Map<String, String> = emptyMap(),
)
