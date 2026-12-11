package com.pbs.tvshows.data.remote

/** Stores synthesized HLS master playlists (ABR) under synthetic `megaplays-master://` URIs. Entries expire with quality tokens. */
interface MasterPlaylistRegistry {
    fun register(key: String, playlist: String): String
    fun get(key: String): String?
    fun evict(key: String)
}
