package com.pbs.tvshows.data.remote

import android.os.SystemClock
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Thread-safe [MasterPlaylistRegistry] with TTL eviction (default 10 min). */
class InMemoryMasterPlaylistRegistry(
    private val ttlMillis: Long = DEFAULT_TTL_MILLIS,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
) : MasterPlaylistRegistry {

    private data class Entry(val playlist: String, val createdAt: Long)

    private val entries = ConcurrentHashMap<String, Entry>()

    override fun register(playlist: String): String {
        val now = clock()
        entries.entries.removeIf { (_, entry) -> now - entry.createdAt > ttlMillis }
        val key = UUID.randomUUID().toString()
        entries[key] = Entry(playlist, now)
        return "$URI_SCHEME://$key"
    }

    override fun get(key: String): String? {
        val entry = entries[key] ?: return null
        if (clock() - entry.createdAt > ttlMillis) {
            entries.remove(key, entry)
            return null
        }
        return entry.playlist
    }

    companion object {
        const val URI_SCHEME = "megaplays-master"
        const val DEFAULT_TTL_MILLIS = 10 * 60 * 1000L
    }
}
