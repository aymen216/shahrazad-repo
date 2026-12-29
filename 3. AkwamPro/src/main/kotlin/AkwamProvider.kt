package com.aymen

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.*

class AkwamProvider : MainAPI() {
    override var mainUrl = "https://akwam.ss"
    override var name = "Shahrazad Akwam"
    override val hasMainPage = true
    override var lang = "ar"
    override val supportedTypes = setOf(TvType.Movie, TvType.TvSeries)

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val doc = app.get("$mainUrl/movies?page=$page").document
        val items = doc.select("div.entry-box").mapNotNull {
            val title = it.selectFirst("h3 a")?.text() ?: return@mapNotNull null
            val href = fixUrl(it.selectFirst("h3 a")?.attr("href") ?: return@mapNotNull null)
            val poster = it.selectFirst("img")?.attr("data-src")
            newMovieSearchResponse(title, href, TvType.Movie) { this.posterUrl = poster }
        }
        return newHomePageResponse("أحدث الأفلام", items)
    }

    override suspend fun search(query: String): List<SearchResponse> {
        val doc = app.get("$mainUrl/search?q=$query").document
        return doc.select("div.entry-box").mapNotNull {
            val title = it.selectFirst("h3 a")?.text() ?: return@mapNotNull null
            val href = fixUrl(it.selectFirst("h3 a")?.attr("href") ?: return@mapNotNull null)
            newMovieSearchResponse(title, href, TvType.Movie)
        }
    }
}
