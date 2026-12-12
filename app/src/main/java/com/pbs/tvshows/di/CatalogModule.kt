package com.pbs.tvshows.di

import com.pbs.tvshows.data.remote.CatalogDataSource
import com.pbs.tvshows.data.remote.yodesi.YodesiCatalogDataSource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CatalogModule {

    @Binds
    @Singleton
    abstract fun bindCatalogDataSource(impl: YodesiCatalogDataSource): CatalogDataSource
}
