package com.pbs.tvshows.data.remote

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.pbs.tvshows.data.remote.net.DohHttpClient
import javax.inject.Inject
import javax.inject.Singleton

/** Uses the same DNS configuration for media playback and stream resolution. */
@Singleton
@OptIn(UnstableApi::class)
class AppDataSourceFactory @Inject constructor() : DataSource.Factory {

    private val factory = OkHttpDataSource.Factory(DohHttpClient.newClient("playback"))

    override fun createDataSource(): DataSource = factory.createDataSource()
}
