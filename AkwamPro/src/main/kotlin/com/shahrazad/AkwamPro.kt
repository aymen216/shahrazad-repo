package com.shahrazad

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.*
import org.jsoup.nodes.Element

class AkwamPro : MainAPI() {
    override var mainUrl = "https://ak.sv"
    override var name = "أكوام برو"
    override val hasMainPage = true
    override var lang = "ar"
    override val supportedTypes = setOf(TvType.Movie, TvType.TvSeries)

    override val mainPage = mainPageOf(
        "$mainUrl/movies?page=" to "أحدث الأفلام",
        "$mainUrl/series?page=" to "أحدث المسلسلات",
        "$mainUrl/shows?page=" to "برامج وعروض",
        "$mainUrl/mix?page=" to "منوعات"
    )

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val doc = app.get(request.data + page).document
        val home = doc.select("div.entry-box-1").mapNotNull { it.toSearchResult() }
        return newHomePageResponse(request.name, home, true)
    }

    private fun Element.toSearchResult(): SearchResponse? {
        val title = this.selectFirst("h3.entry-title a")?.text()?.trim() ?: return null
        val href = fixUrl(this.selectFirst("h3.entry-title a")?.attr("href") ?: return null)
        val posterUrl = fixUrlNull(
            this.selectFirst("img")?.attr("data-src")
                ?: this.selectFirst("img")?.attr("src")
        )
        val isSeries = href.contains("/series/") || href.contains("/shows/")

        return if (isSeries) {
            newTvSeriesSearchResponse(title, href, TvType.TvSeries) {
                this.posterUrl = posterUrl
            }
        } else {
            newMovieSearchResponse(title, href, TvType.Movie) {
                this.posterUrl = posterUrl
            }
        }
    }

    override suspend fun search(query: String): List<SearchResponse> {
        val doc = app.get("$mainUrl/search?q=$query").document
        return doc.select("div.entry-box-1").mapNotNull { it.toSearchResult() }
    }

    override suspend fun load(url: String): LoadResponse? {
        val doc = app.get(url).document
        val title = doc.selectFirst("h1.entry-title")?.text()?.trim() ?: return null
        val poster = fixUrlNull(doc.selectFirst("div.col-lg-3 img")?.attr("src"))
        val plot = doc.selectFirst("div.widget-body p")?.text()?.trim()
        val year = doc.select("div.font-size-16 span").firstOrNull { it.text().contains("السنة") }
            ?.text()?.filter { it.isDigit() }?.toIntOrNull()
        val tags = doc.select("div.font-size-16 a.badge").map { it.text() }

        val isSeries = url.contains("/series/") || url.contains("/shows/")
        return if (isSeries) {
            val episodes = doc.select("div.bg-primary2 a, div.entry-box-1 a.box").mapNotNull { ep ->
                val epHref = fixUrl(ep.attr("href"))
                val epName = ep.text().trim().ifEmpty { "حلقة" }
                newEpisode(epHref) {
                    this.name = epName
                }
            }.reversed()

            newTvSeriesLoadResponse(title, url, TvType.TvSeries, episodes) {
                this.posterUrl = poster
                this.backgroundPosterUrl = poster
                this.plot = plot
                this.year = year
                this.tags = tags
            }
        } else {
            newMovieLoadResponse(title, url, TvType.Movie, url) {
                this.posterUrl = poster
                this.backgroundPosterUrl = poster
                this.plot = plot
                this.year = year
                this.tags = tags
            }
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val doc = app.get(data).document
        doc.select("a.link-btn, a[href*='/watch/'], a[href*='/download/']").forEach { link ->
            val watchUrl = fixUrl(link.attr("href"))
            val watchDoc = app.get(watchUrl).document
            watchDoc.select("video source, a.link.btn").forEach { src ->
                val videoUrl = src.attr("src").ifEmpty { src.attr("href") }
                if (videoUrl.startsWith("http")) {
                    callback.invoke(
                        newExtractorLink(
                            source = name,
                            name = "$name - سيرفر مباشر",
                            url = videoUrl,
                            type = INFER_TYPE
                        )
                    )
                }
            }
        }
        return true
    }
}
