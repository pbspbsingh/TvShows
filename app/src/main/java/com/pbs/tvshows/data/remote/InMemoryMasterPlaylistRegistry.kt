package com.pbs.tvshows.data.remote

import java.util.concurrent.ConcurrentHashMap

/** Thread-safe [MasterPlaylistRegistry] with TTL eviction (default 10 min). */
class InMemoryMasterPlaylistRegistry(
    private val ttlMillis: Long = DEFAULT_TTL_MILLIS,
    private val clock: () -> Long = System::currentTimeMillis,
) : MasterPlaylistRegistry {

    private data class Entry(val playlist: String, val createdAt: Long)

    private val entries = ConcurrentHashMap<String, Entry>()

    override fun register(key: String, playlist: String): String {
        entries[key] = Entry(playlist, clock())
        return "$URI_SCHEME://$key"
    }

    override fun get(key: String): String? {
        val entry = entries[key] ?: return null
        if (clock() - entry.createdAt > ttlMillis) {
            entries.remove(key)
            return null
        }
        return entry.playlist
    }

    override fun evict(key: String) {
        entries.remove(key)
    }

    companion object {
        const val URI_SCHEME = "megaplays-master"
        const val DEFAULT_TTL_MILLIS = 10 * 60 * 1000L
    }
}
