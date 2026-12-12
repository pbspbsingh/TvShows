package com.pbs.tvshows.data.remote

import android.net.Uri
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.pbs.tvshows.data.remote.net.DohHttpClient
import okhttp3.OkHttpClient
import java.io.FileNotFoundException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Playback [DataSource.Factory]: serves synthesized `megaplays-master://`
 * playlists from the [MasterPlaylistRegistry] in memory; every other URI is
 * fetched over HTTP with DNS via Cloudflare DoH — the same resolution path as
 * the catalog and resolver clients.
 */
@Singleton
class AppDataSourceFactory @Inject constructor(
    private val playlistRegistry: MasterPlaylistRegistry,
) : DataSource.Factory {

    private val httpClient: OkHttpClient = DohHttpClient.newClient("playback")

    override fun createDataSource(): DataSource =
        RegistryAwareDataSource(playlistRegistry, httpClient)
}

/**
 * Branches on URI scheme at [open] time. One instance per
 * [DataSource.Factory.createDataSource] call, per the Media3 contract.
 */
private class RegistryAwareDataSource(
    private val playlistRegistry: MasterPlaylistRegistry,
    httpClient: OkHttpClient,
) : DataSource {

    private val httpDataSource: DataSource =
        OkHttpDataSource.Factory(httpClient).createDataSource()

    private var content: ByteArray? = null
    private var position = 0
    private var openedUri: Uri? = null

    override fun open(dataSpec: DataSpec): Long {
        openedUri = dataSpec.uri
        return if (dataSpec.uri.scheme == InMemoryMasterPlaylistRegistry.URI_SCHEME) {
            val key = dataSpec.uri.host
                ?: throw FileNotFoundException("Master playlist URI without key: $dataSpec")
            val playlist = playlistRegistry.get(key)
                ?: throw FileNotFoundException("Master playlist expired or unknown: $dataSpec")
            val bytes = playlist.toByteArray(Charsets.UTF_8)
            content = bytes
            position = 0
            bytes.size.toLong()
        } else {
            httpDataSource.open(dataSpec)
        }
    }

    override fun read(buffer: ByteArray, offset: Int, readLength: Int): Int {
        val bytes = content ?: return httpDataSource.read(buffer, offset, readLength)
        if (position >= bytes.size) return -1
        val count = minOf(readLength, bytes.size - position)
        System.arraycopy(bytes, position, buffer, offset, count)
        position += count
        return count
    }

    override fun getUri(): Uri? = openedUri

    override fun addTransferListener(transferListener: TransferListener) {
        // Forwarded so HTTP playback keeps full transfer fidelity; the
        // in-memory path simply never emits events.
        httpDataSource.addTransferListener(transferListener)
    }

    override fun close() {
        content = null
        httpDataSource.close()
    }
}