package com.pbs.tvshows.data.remote.yodesi

import com.pbs.tvshows.data.remote.CatalogChannel
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YodesiCatalogParserTest {

    @Test
    fun `parses channel cards and skips a card without a name`() {
        val page = Jsoup.parse(
            """
            <a class="dp-ch" href="/channel/star-plus/"><img src="/logos/star.png"><strong>Star Plus</strong></a>
            <a class="rm-ch" href="/channel/sony/"><strong>Sony</strong></a>
            <a class="dp-ch" href="/channel/broken/"></a>
            """.trimIndent(),
            "https://yodesi.com.co/",
        )

        assertEquals(
            listOf(
                CatalogChannel("star-plus", "Star Plus", "https://yodesi.com.co/logos/star.png"),
                CatalogChannel("sony", "Sony", null),
            ),
            YodesiCatalogParser.channels(page),
        )
    }

    @Test
    fun `parses show dates and tolerates missing or invalid date text`() {
        val page = Jsoup.parse(
            """
            <article class="rm-show">
              <a class="rm-show-media" href="/category/anupama/"><img src="/images/anupama.jpg"></a>
              <h3 class="rm-show-title">Anupama</h3>
              <p class="rm-show-meta"><span>12 episodes</span><span>Latest 11 Dec 2026</span></p>
            </article>
            <article class="rm-show">
              <a class="rm-show-media" href="/category/another/"></a><h3 class="rm-show-title">Another Show</h3>
              <p class="rm-show-meta"><span>Latest TBD</span></p>
            </article>
            """.trimIndent(),
            "https://yodesi.com.co/channel/star-plus/",
        )

        val shows = YodesiCatalogParser.shows(page, "star-plus")
        assertEquals(listOf("anupama", "another"), shows.map { it.slug })
        assertEquals("2026-12-11", shows.first().latestAirDate)
        assertEquals("https://yodesi.com.co/images/anupama.jpg", shows.first().thumbnailUrl)
        assertNull(shows.last().latestAirDate)
    }

    @Test
    fun `reads episode links in the episode section and detects the last page`() {
        val page = Jsoup.parse(
            """
            <article class="rm-ep"><a class="rm-ep-media" href="/featured/"></a></article>
            <section class="rm-latest">
              <article class="rm-ep is-article"><a class="rm-ep-media" href="/news/"></a></article>
              <article class="rm-ep">
                <a class="rm-ep-media" href="/anupama/123/"></a>
                <time class="rm-airdate" datetime="2026-12-11"></time>
              </article>
              <a rel="next" href="/category/anupama/page/2/">Next</a>
            </section>
            """.trimIndent(),
            "https://yodesi.com.co/category/anupama/",
        )

        val episodes = YodesiCatalogParser.episodes(page, "anupama")
        assertEquals("https://yodesi.com.co/anupama/123/", episodes.items.single().episodeUrl)
        assertEquals("2026-12-11", episodes.items.single().airDate)
        assertTrue(episodes.hasNext)

        page.select("a[rel=next]").remove()
        assertFalse(YodesiCatalogParser.episodes(page, "anupama").hasNext)
    }
}
