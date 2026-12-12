package com.pbs.tvshows.di

import com.pbs.tvshows.data.remote.CatalogDataSource
import com.pbs.tvshows.data.remote.CatalogProviderRegistry
import com.pbs.tvshows.data.remote.CatalogProviderRegistryImpl
import com.pbs.tvshows.data.remote.yodesi.YodesiCatalogDataSource
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CatalogModule {

    @Binds
    @IntoSet
    @Singleton
    abstract fun yodesiCatalog(impl: YodesiCatalogDataSource): CatalogDataSource

    companion object {
        @Provides
        @Singleton
        fun provideCatalogRegistry(
            // Kotlin's Set<CatalogDataSource> erases to Set<? extends ...>, which
            // won't match Dagger's Set<CatalogDataSource> multibinding binding.
            providers: @JvmSuppressWildcards Set<CatalogDataSource>,
        ): CatalogProviderRegistry =
            CatalogProviderRegistryImpl(providers)
    }
}
