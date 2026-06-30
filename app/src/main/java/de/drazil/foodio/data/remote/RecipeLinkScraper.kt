package de.drazil.foodio.data.remote

/**
 * Reiner, netzunabhängiger Scraper für die Trefferliste einer HTML-Suchseite:
 * sammelt Anker, deren (absolute) URL dem **Detailseiten-Muster** einer Quelle
 * entspricht, samt Titel und – falls vorhanden – Vorschaubild.
 *
 * Generalisierung des bella-cucina-Ansatzes ([BellaCucinaParser.parseSearchResults]),
 * gemeinsam genutzt von den JSON-LD-Quellen ([JsonLdRecipeSource]). Bewusst
 * best-effort: Such-HTML ist je Seite unterschiedlich und nicht live verifiziert;
 * das *Detail*-Muster ist dagegen stabil und filtert Navigations-/Kategorie-Links
 * zuverlässig heraus. Reiner JVM-Code → unit-testbar.
 */
object RecipeLinkScraper {

    /** Ein Suchtreffer: absolute Detail-URL, Titel, optionales Vorschaubild. */
    data class Hit(val url: String, val title: String, val thumb: String?)

    /**
     * Findet alle Treffer in [html], deren Detail-URL auf [detailPattern] passt.
     * [base] macht root-relative Links absolut. Reihenfolge des ersten Auftretens
     * bleibt erhalten, Duplikate (gleiche URL) werden zusammengeführt.
     */
    fun scrape(html: String, detailPattern: Regex, base: String, limit: Int = 20): List<Hit> {
        val hits = LinkedHashMap<String, Hit>()
        ANCHOR.findAll(html).forEach { m ->
            val attrs = m.groupValues[1]
            val inner = m.groupValues[2]
            val href = HREF.find(attrs)?.groupValues?.get(1) ?: return@forEach
            val url = absolute(href, base) ?: return@forEach
            if (!detailPattern.matches(url)) return@forEach

            val title = (TITLE_ATTR.find(attrs)?.groupValues?.get(1)
                ?: ARIA_LABEL.find(attrs)?.groupValues?.get(1)
                ?: HtmlText.stripHtml(inner))
                .let(HtmlText::unescape).trim()
            if (title.isEmpty()) return@forEach

            val thumb = IMG_SRC.find(inner)?.groupValues?.get(1)
            // Ersten Treffer behalten, aber ein später gefundenes Bild nachtragen.
            val existing = hits[url]
            if (existing == null) hits[url] = Hit(url, title, thumb)
            else if (existing.thumb == null && thumb != null) hits[url] = existing.copy(thumb = thumb)
        }
        return hits.values.take(limit)
    }

    /** Macht eine (ggf. root-relative) URL absolut; verwirft fremde Hosts. */
    private fun absolute(href: String, base: String): String? {
        val url = when {
            href.startsWith("http") -> href
            href.startsWith("//") -> "https:$href"
            href.startsWith("/") -> "$base$href"
            else -> "$base/$href"
        }
        return url.takeIf { it.startsWith("$base/") }
    }

    private val OPTS = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    private val ANCHOR = Regex("""<a\b([^>]*)>(.*?)</a>""", OPTS)
    private val HREF = Regex("""\bhref\s*=\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
    private val TITLE_ATTR = Regex("""\btitle\s*=\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
    private val ARIA_LABEL = Regex("""\baria-label\s*=\s*"([^"]+)"""", RegexOption.IGNORE_CASE)

    // src oder data-src (lazy-loaded Vorschaubilder).
    private val IMG_SRC =
        Regex("""<img\b[^>]*?\b(?:data-src|src)\s*=\s*"([^"]+)"""", OPTS)
}
