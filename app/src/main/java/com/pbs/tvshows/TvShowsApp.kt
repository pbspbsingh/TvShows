package com.pbs.tvshows

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.pbs.tvshows.data.remote.net.DohHttpClient
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TvShowsApp :
    Application(),
    SingletonImageLoader.Factory {

    override fun newImageLoader(context: Context): ImageLoader = ImageLoader.Builder(context)
        .components {
            add(OkHttpNetworkFetcherFactory(callFactory = { DohHttpClient.newClient("thumbnails") }))
        }
        .build()
}
