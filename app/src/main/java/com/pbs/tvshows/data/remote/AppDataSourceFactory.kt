package com.pbs.tvshows.data.remote

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.pbs.tvshows.data.remote.net.DohHttpClient
import java.io.FileNotFoundException
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.OkHttpClient

/**
 * Playback [DataSource.Factory]: serves synthesized `megaplays-master://`
 * playlists from the [MasterPlaylistRegistry] in memory; every other URI is
 * fetched over HTTP with DNS via Cloudflare DoH — the same resolution path as
 * the catalog and resolver clients.
 */
@Singleton
@OptIn(UnstableApi::class)
class AppDataSourceFactory @Inject constructor(private val playlistRegistry: MasterPlaylistRegistry) :
    DataSource.Factory {

    private val httpClient: OkHttpClient = DohHttpClient.newClient("playback")

    override fun createDataSource(): DataSource = RegistryAwareDataSource(playlistRegistry, httpClient)
}

/**
 * Branches on URI scheme at [open] time. One instance per
 * [DataSource.Factory.createDataSource] call, per the Media3 contract.
 */
@OptIn(UnstableApi::class)
private class RegistryAwareDataSource(private val playlistRegistry: MasterPlaylistRegistry, httpClient: OkHttpClient) :
    DataSource {

    private val httpDataSource: DataSource =
        OkHttpDataSource.Factory(httpClient).createDataSource()

    private val playlistDataSource = ByteArrayDataSource { uri ->
        val key = uri.host ?: throw FileNotFoundException("Master playlist URI has no key")
        val playlist = playlistRegistry.get(key) ?: throw FileNotFoundException("Master playlist expired or unknown")
        playlist.toByteArray(Charsets.UTF_8)
    }
    private var activeDataSource: DataSource? = null

    override fun open(dataSpec: DataSpec): Long {
        val source = if (dataSpec.uri.scheme == InMemoryMasterPlaylistRegistry.URI_SCHEME) {
            playlistDataSource
        } else {
            httpDataSource
        }
        activeDataSource = source
        return source.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, readLength: Int): Int =
        checkNotNull(activeDataSource).read(buffer, offset, readLength)

    override fun getUri(): Uri? = activeDataSource?.uri

    override fun getResponseHeaders(): Map<String, List<String>> = activeDataSource?.responseHeaders.orEmpty()

    override fun addTransferListener(transferListener: TransferListener) {
        httpDataSource.addTransferListener(transferListener)
        playlistDataSource.addTransferListener(transferListener)
    }

    override fun close() {
        val source = activeDataSource
        activeDataSource = null
        source?.close()
    }
}
