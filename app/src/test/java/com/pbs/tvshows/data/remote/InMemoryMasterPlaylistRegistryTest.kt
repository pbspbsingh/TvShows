package com.pbs.tvshows.data.remote

import java.net.URI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InMemoryMasterPlaylistRegistryTest {

    @Test
    fun `registered playlists can be looked up by their URI hosts`() {
        val registry = InMemoryMasterPlaylistRegistry(clock = { 0L })
        val first = URI.create(registry.register("first playlist"))
        val second = URI.create(registry.register("second playlist"))

        assertEquals(InMemoryMasterPlaylistRegistry.URI_SCHEME, first.scheme)
        assertNotEquals(first.host, second.host)
        assertEquals("first playlist", registry.get(first.host))
        assertEquals("second playlist", registry.get(second.host))
    }

    @Test
    fun `an expired playlist cannot be read`() {
        var now = 0L
        val registry = InMemoryMasterPlaylistRegistry(ttlMillis = 100L, clock = { now })
        val key = URI.create(registry.register("playlist")).host

        now = 99L
        assertEquals("playlist", registry.get(key))
        now = 101L
        assertNull(registry.get(key))
    }
}
