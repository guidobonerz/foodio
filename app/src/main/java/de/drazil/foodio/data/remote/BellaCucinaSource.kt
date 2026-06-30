package de.drazil.foodio.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * [RecipeSource] für bella-cucina.de. **Experimentell.** Die Seite ist eine
 * klassische PHP-Seite (Rezepte unter `/<slug>.php`) **ohne** strukturierte
 * Rezeptdaten (kein JSON-LD/Schema.org). Strategie, an der echten Seite
 * ermittelt:
 *
 * - **Suche**: WordPress-HTML-Suche `/?s=<query>`; Treffer = Anker auf
 *   `.php`-Seiten mit Vorschaubild (siehe [BellaCucinaParser]).
 * - **Detail**: die `.php`-Seite laden, in Klartext wandeln ([HtmlText]) und über
 *   Textmarken („Zutaten:" / „Zubereitung" / „Portionen:") zerlegen.
 *
 * Diese Klasse kümmert sich nur um HTTP und Orchestrierung; das (fragile)
 * Parsen liegt – testbar – in [BellaCucinaParser]. Die Rezept-ID ist die
 * Base64-URL-kodierte Seiten-URL (transportierbar als ein Pfadsegment).
 */
class BellaCucinaSource(
    private val client: OkHttpClient = defaultClient(),
) : RecipeSource {

    override val id: String = ID
    override val enabled: Boolean = true
    override val experimental: Boolean = true

    // Diät best-effort über die Such-Query; Bewertung liefert die Seite nicht.
    override val capabilities: SourceCapabilities =
        SourceCapabilities(serverRating = false, serverDiet = true)

    override suspend fun search(query: String, filters: RecipeFilters): List<PortalSearchItem> =
        withContext(Dispatchers.IO) {
            val q = SearchQuery.enrich(query, filters)
            if (q.isEmpty()) return@withContext emptyList()
            val enc = URLEncoder.encode(q, Charsets.UTF_8.name())
            val html = getString("${BellaCucinaParser.BASE}/?s=$enc")
            val candidates = BellaCucinaParser.parseSearchResults(html).take(VERIFY_LIMIT)

            // Jeden Treffer prüfen: Seiten ohne erkennbare Zutatenliste (reine
            // Artikel oder nicht-parsebare Rezepte) tauchen nicht in der Suche auf.
            coroutineScope {
                candidates.map { hit ->
                    async {
                        val hasIngredients = runCatching {
                            val page = getString(hit.url)
                            BellaCucinaParser.parseIngredients(HtmlText.stripHtml(page)).isNotEmpty()
                        }.getOrDefault(false)
                        if (hasIngredients) {
                            PortalSearchItem(
                                sourceId = ID,
                                id = encodeUrl(hit.url),
                                title = hit.title,
                                imageUrl = hit.thumb,
                                rating = 0.0,
                                votes = 0,
                            )
                        } else null
                    }
                }.awaitAll().filterNotNull()
            }
        }

    override suspend fun loadDetail(id: String): RemoteRecipe = withContext(Dispatchers.IO) {
        val url = decodeUrl(id)
        val html = getString(url)
        val text = HtmlText.stripHtml(html)
        RemoteRecipe(
            sourceId = ID,
            id = id,
            title = BellaCucinaParser.pageTitle(html),
            servings = BellaCucinaParser.parseServings(text),
            steps = BellaCucinaParser.parseSteps(text),
            imageUrl = BellaCucinaParser.ogImage(html),
            ingredients = BellaCucinaParser.parseIngredients(text),
            difficulty = BellaCucinaParser.parseDifficulty(text),
            prepTime = BellaCucinaParser.parsePrepTime(text),
            sourceUrl = url,
        )
    }

    override suspend fun downloadImage(url: String): ByteArray = withContext(Dispatchers.IO) {
        client.newCall(request(url)).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} für $url")
            resp.body?.bytes() ?: error("Leere Antwort für $url")
        }
    }

    private fun getString(url: String): String =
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
        const val ID = "bella_cucina"

        // Obergrenze der Treffer, die wir per Detail-Abruf auf Zutaten prüfen
        // (jeder Kandidat = ein zusätzlicher HTTP-Request; bewusst begrenzt).
        private const val VERIFY_LIMIT = 12
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 16) Foodio/0.1 (recipe import)"

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}
