package com.pbs.tvshows.data.remote

/**
 * Resolves an episode URL into a playable media source.
 * Tokens are short-lived; resolve fresh at play time, never cache.
 */
interface StreamResolver {
    val providerId: String

    /** Episode structure: how many sequential parts and the embed URL for each. */
    suspend fun episodeInfo(episodeUrl: String): EpisodeInfo

    /** Resolves one part. [part] is 1-based; must be within [EpisodeInfo.partCount]. */
    suspend fun resolve(episodeUrl: String, part: Int = 1): ResolvedStream
}

/**
 * Part structure of an episode. [embedUrls] has one entry per part, in order
 * (index 0 = part 1). Multi-part episodes play sequentially.
 */
data class EpisodeInfo(
    val partCount: Int,
    val embedUrls: List<String>,
) {
    init {
        require(partCount >= 1) { "partCount must be >= 1" }
        require(embedUrls.size == partCount) { "embedUrls size must equal partCount" }
    }
}
