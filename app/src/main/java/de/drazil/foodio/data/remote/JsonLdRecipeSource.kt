package de.drazil.foodio.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * Gemeinsame [RecipeSource]-Basis für SEO-getriebene Rezeptseiten, die ihre
 * Rezepte als schema.org/Recipe-JSON-LD ausliefern. Die Basis kümmert sich um
 * HTTP, Trefferliste ([RecipeLinkScraper]) und Detail-Parsing
 * ([JsonLdRecipeParser]); jede konkrete Quelle liefert nur ihre Such-URL und das
 * Muster ihrer Detailseiten.
 *
 * Alle abgeleiteten Quellen sind **experimentell**: Das Detail-Parsing über
 * JSON-LD ist robust, die *Such*-Markups sind jedoch je Seite unterschiedlich
 * und (mangels Login/JS-Rendering) nicht live verifiziert. Die Detail-URL wird –
 * wie bei [BellaCucinaSource] – Base64-URL-kodiert als Rezept-`id` transportiert.
 */
abstract class JsonLdRecipeSource(
    private val client: OkHttpClient = defaultClient(),
) : RecipeSource {

    override val enabled: Boolean = true
    override val experimental: Boolean = true

    // Bewertung liefern die Seiten nicht zuverlässig; Diät best-effort über die Query.
    override val capabilities: SourceCapabilities =
        SourceCapabilities(serverRating = false, serverDiet = true)

    /** Basis-URL der Quelle (Schema + Host, ohne Slash am Ende). */
    protected abstract val base: String

    /** Such-URL für [query] (bereits diät-angereichert, noch nicht kodiert). */
    protected abstract fun searchUrl(query: String): String

    /** Muster, das ausschließlich auf absolute Detailseiten-URLs passt. */
    protected abstract val detailPattern: Regex

    override suspend fun search(query: String, filters: RecipeFilters): List<PortalSearchItem> =
        withContext(Dispatchers.IO) {
            val q = SearchQuery.enrich(query, filters)
            if (q.isEmpty()) return@withContext emptyList()
            val html = getString(searchUrl(q))
            RecipeLinkScraper.scrape(html, detailPattern, base, SEARCH_LIMIT).map { hit ->
                PortalSearchItem(
                    sourceId = id,
                    id = encodeUrl(hit.url),
                    title = hit.title,
                    imageUrl = hit.thumb,
                    rating = 0.0,
                    votes = 0,
                )
            }
        }

    override suspend fun loadDetail(id: String): RemoteRecipe = withContext(Dispatchers.IO) {
        val url = decodeUrl(id)
        val html = getString(url)
        (JsonLdRecipeParser.parse(html, this@JsonLdRecipeSource.id, id)
            ?: error("Keine Rezeptdaten (JSON-LD) auf $url gefunden."))
            .copy(sourceUrl = url)
    }

    override suspend fun downloadImage(url: String): ByteArray = withContext(Dispatchers.IO) {
        client.newCall(request(url)).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} für $url")
            resp.body?.bytes() ?: error("Leere Antwort für $url")
        }
    }

    protected fun getString(url: String): String =
        client.newCall(request(url)).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} für $url")
            resp.body?.string() ?: error("Leere Antwort für $url")
        }

    private fun request(url: String): Request =
        Request.Builder().url(url).header("User-Agent", USER_AGENT).build()

    private fun encodeUrl(url: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(url.toByteArray(Charsets.UTF_8))

    private fun decodeUrl(id: String): String =
        String(Base64.getUrlDecoder().decode(id), Charsets.UTF_8)

    companion object {
        // Obergrenze der Treffer pro Suche – die Detailseiten werden erst beim
        // Öffnen geladen, hier wird nur die Trefferliste begrenzt.
        private const val SEARCH_LIMIT = 20
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 16) Foodio/0.1 (recipe import)"

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}
