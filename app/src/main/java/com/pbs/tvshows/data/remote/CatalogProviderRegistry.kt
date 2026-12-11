package com.pbs.tvshows.data.remote

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Runtime provider selector; repository observes [activeProvider] and re-fetches on change. */
interface CatalogProviderRegistry {
    val providers: Map<String, CatalogDataSource>
    val activeProvider: StateFlow<CatalogDataSource>
    fun setActive(providerId: String)
    fun get(providerId: String): CatalogDataSource?
}

@Singleton
class CatalogProviderRegistryImpl @Inject constructor(
    providers: Set<CatalogDataSource>,
) : CatalogProviderRegistry {

    override val providers: Map<String, CatalogDataSource> =
        providers.associateBy { it.providerId }

    private val _activeProvider = MutableStateFlow(
        providers.firstOrNull()
            ?: error("CatalogProviderRegistry requires at least one CatalogDataSource")
    )
    override val activeProvider: StateFlow<CatalogDataSource> = _activeProvider.asStateFlow()

    override fun setActive(providerId: String) {
        providers[providerId]?.let { _activeProvider.value = it }
    }

    override fun get(providerId: String): CatalogDataSource? = providers[providerId]
}
