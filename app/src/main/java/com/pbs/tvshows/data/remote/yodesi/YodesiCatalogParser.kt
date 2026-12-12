package com.pbs.tvshows.data.remote.yodesi

import com.pbs.tvshows.data.remote.CatalogChannel
import com.pbs.tvshows.data.remote.CatalogEpisode
import com.pbs.tvshows.data.remote.CatalogPage
import com.pbs.tvshows.data.remote.CatalogShow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

internal object YodesiCatalogParser {

    private val showDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

    fun channels(page: Document): List<CatalogChannel> =
        page.select("a.dp-ch[href^=/channel/], a.rm-ch[href^=/channel/]").mapNotNull { card ->
            val slug = card.attr("href").removePrefix("/channel/").trimEnd('/')
            val name = card.selectFirst("strong")?.text().orEmpty()
            if (slug.isBlank() || name.isBlank()) return@mapNotNull null
            CatalogChannel(slug, name, card.imageUrl())
        }

    fun shows(page: Document, channelSlug: String): List<CatalogShow> =
        page.select("article.rm-show").mapNotNull { card ->
            val slug = card.selectFirst("a.rm-show-media[href^=/category/]")?.attr("href")
                ?.removePrefix("/category/")?.trimEnd('/').orEmpty()
            val title = card.selectFirst("h3.rm-show-title")?.text().orEmpty()
            if (slug.isBlank() || title.isBlank()) return@mapNotNull null
            val date = card.select("p.rm-show-meta span")
                .firstOrNull { it.text().startsWith("Latest ") }?.text()?.removePrefix("Latest ")?.trim()
            CatalogShow(slug, title, channelSlug, card.imageUrl(), date?.let(::parseShowDate))
        }

    fun episodes(page: Document, showSlug: String): CatalogPage<CatalogEpisode> {
        val episodes = page.select(".rm-latest article.rm-ep:not(.is-article)").mapNotNull { card ->
            val url = card.selectFirst("a.rm-ep-media[href]")?.absUrl("href")
                ?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val date = card.selectFirst("time.rm-airdate[datetime]")?.attr("datetime")
            CatalogEpisode(url, showSlug, date, card.imageUrl(), partCount = 1)
        }
        val hasNext = page.selectFirst(".rm-latest a[rel=next][href], head link[rel=next][href]") != null
        return CatalogPage(episodes, hasNext)
    }

    private fun Element.imageUrl(): String? = selectFirst("img[src]")?.absUrl("src")?.takeIf { it.isNotEmpty() }

    private fun parseShowDate(date: String): String? = try {
        LocalDate.parse(date, showDate).toString()
    } catch (_: DateTimeParseException) {
        null
    }
}
