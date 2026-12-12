package com.pbs.tvshows.data.remote

/**
 * Resolves an episode URL into a playable media source.
 * Tokens are short-lived; resolve fresh at play time, never cache.
 */
interface StreamResolver {
    val providerId: String
    suspend fun resolve(episodeUrl: String, part: Int = 1): ResolvedStream
}
