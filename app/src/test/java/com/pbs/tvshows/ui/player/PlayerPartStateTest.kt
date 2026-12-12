package com.pbs.tvshows.ui.player

import com.pbs.tvshows.data.remote.EpisodeInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerPartStateTest {

    @Test
    fun `episode info keeps part count in range`() {
        val info = EpisodeInfo(partCount = 3, embedUrls = listOf("a", "b", "c"))
        assertEquals(3, info.partCount)
        assertEquals(1..3, 1..info.partCount)
    }
}
