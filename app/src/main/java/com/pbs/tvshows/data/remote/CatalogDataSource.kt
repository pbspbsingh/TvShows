package com.pbs.tvshows.data.remote

/** Catalog data source: Channel → Show → Episode hierarchy. Provider-agnostic; selected via [CatalogProviderRegistry]. */
interface CatalogDataSource {
    val providerId: String
    suspend fun fetchChannels(): List<CatalogChannel>
    suspend fun fetchShows(channelSlug: String): List<CatalogShow>
    suspend fun fetchEpisodes(showSlug: String, page: Int = 1): CatalogPage<CatalogEpisode>
}

data class CatalogPage<T>(val items: List<T>, val hasNext: Boolean)

data class CatalogChannel(val slug: String, val name: String, val logoUrl: String?)

data class CatalogShow(
    val slug: String,
    val title: String,
    val channelSlug: String,
    val thumbnailUrl: String?,
    val latestAirDate: String?,
)

/** [episodeUrl] is input to [StreamResolver.resolve]. [partCount] > 1 = sequential parts. */
data class CatalogEpisode(
    val episodeUrl: String,
    val showSlug: String,
    val airDate: String?,
    val thumbnailUrl: String?,
    val partCount: Int,
)
