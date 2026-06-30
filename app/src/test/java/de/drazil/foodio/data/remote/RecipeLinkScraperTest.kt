package de.drazil.foodio.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests für den generischen Treffer-Scraper ([RecipeLinkScraper]), der aus einer
 * Such-HTML die Detail-Links der jeweiligen Quelle zieht. Geprüft wird die
 * Filterung über das Detail-Muster, Titel-/Bild-Extraktion und das Auflösen
 * relativer Links – an Beispiel-Mustern der vier neuen Quellen.
 */
class RecipeLinkScraperTest {

    private val kochbarPattern =
        Regex("""^https://www\.kochbar\.de/rezept/\d+/[^"]+\.html$""", RegexOption.IGNORE_CASE)
    private val marcelPaaPattern =
        Regex("""^https://www\.marcelpaa\.com/rezepte/(?!rezept-kategorien/)[^"/]+/?$""", RegexOption.IGNORE_CASE)

    @Test
    fun `keeps only detail links and reads title attr and thumbnail`() {
        val html = """
            <div>
              <a href="/rezept/447288/Lasagne.html" title="Lasagne klassisch">
                <img data-src="https://img.kochbar.de/lasagne-360.jpg" alt="x">
              </a>
            </div>
            <a href="/rezepte/lasagne.html" title="Lasagne Rezepte">Mehr Lasagne</a>
            <a href="/magazin/artikel-12.html" title="Artikel">Kein Rezept</a>
        """.trimIndent()

        val hits = RecipeLinkScraper.scrape(html, kochbarPattern, "https://www.kochbar.de")
        assertEquals(1, hits.size)
        assertEquals("https://www.kochbar.de/rezept/447288/Lasagne.html", hits[0].url)
        assertEquals("Lasagne klassisch", hits[0].title)
        assertEquals("https://img.kochbar.de/lasagne-360.jpg", hits[0].thumb)
    }

    @Test
    fun `falls back to anchor text when no title attribute`() {
        val html = """
            <a href="https://www.kochbar.de/rezept/92974/Lasagne.html"><span>Schnelle Lasagne</span></a>
        """.trimIndent()
        val hits = RecipeLinkScraper.scrape(html, kochbarPattern, "https://www.kochbar.de")
        assertEquals(1, hits.size)
        assertEquals("Schnelle Lasagne", hits[0].title)
    }

    @Test
    fun `deduplicates the same url and backfills a missing thumbnail`() {
        // Textlink zuerst (kein Bild), danach Bildkachel auf dieselbe URL.
        val html = """
            <a href="/rezept/216596/Lasagne-al-forno.html" title="Lasagne al forno">Lasagne al forno</a>
            <a href="/rezept/216596/Lasagne-al-forno.html" title="Lasagne al forno">
              <img src="https://img.kochbar.de/forno.jpg">
            </a>
        """.trimIndent()
        val hits = RecipeLinkScraper.scrape(html, kochbarPattern, "https://www.kochbar.de")
        assertEquals(1, hits.size)
        assertEquals("https://img.kochbar.de/forno.jpg", hits[0].thumb)
    }

    @Test
    fun `marcelpaa pattern excludes category archive links`() {
        val html = """
            <a href="https://www.marcelpaa.com/rezepte/muehlebrot/" title="Mühlebrot">Mühlebrot</a>
            <a href="https://www.marcelpaa.com/rezepte/rezept-kategorien/brote/" title="Brote">Brote</a>
        """.trimIndent()
        val hits = RecipeLinkScraper.scrape(html, marcelPaaPattern, "https://www.marcelpaa.com")
        assertEquals(1, hits.size)
        assertEquals("https://www.marcelpaa.com/rezepte/muehlebrot/", hits[0].url)
        assertTrue(hits.none { it.url.contains("rezept-kategorien") })
    }

    @Test
    fun `respects the result limit`() {
        val html = (1..30).joinToString("\n") {
            """<a href="/rezept/$it/R-$it.html" title="R $it">R $it</a>"""
        }
        val hits = RecipeLinkScraper.scrape(html, kochbarPattern, "https://www.kochbar.de", limit = 5)
        assertEquals(5, hits.size)
    }
}
