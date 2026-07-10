package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.RecipeIngredient

/**
 * Reine, netzunabhängige Parser für bella-cucina.de (HTML-Suche + Klartext der
 * `.php`-Rezeptseiten). Ausgelagert aus [BellaCucinaSource], damit sich das
 * fragile Scraping per Unit-Test absichern lässt.
 */
object BellaCucinaParser {

    const val BASE = "https://www.bella-cucina.de"

    /** Ein Suchtreffer der HTML-Suche. */
    data class Hit(val url: String, val title: String, val thumb: String?)

    /**
     * Wertet die `/?s=`-Trefferseite aus: Anker auf `.php`-Seiten (mit
     * `title`-Attribut) plus Vorschaubild. Auf Rezepte gefiltert (Titel/URL
     * enthält „rezept"); Navigations-/Kategorie-Links ohne `.php` fallen heraus.
     */
    fun parseSearchResults(html: String): List<Hit> {
        val titles = LinkedHashMap<String, String>()
        ANCHOR_TITLE.findAll(html).forEach { m ->
            val url = absolute(m.groupValues[1]) ?: return@forEach
            val title = HtmlText.unescape(m.groupValues[2]).trim()
            if (title.isNotEmpty()) titles.putIfAbsent(url, title)
        }
        val thumbs = HashMap<String, String>()
        ANCHOR_IMG.findAll(html).forEach { m ->
            val url = absolute(m.groupValues[1]) ?: return@forEach
            thumbs.putIfAbsent(url, m.groupValues[2])
        }
        return titles.entries
            .filter { (url, title) -> title.contains("rezept", true) || url.contains("rezept", true) }
            .map { (url, title) -> Hit(url, title, thumbs[url]) }
    }

    /** Zutaten zwischen „Zutaten" und der nächsten Abschnittsmarke. */
    fun parseIngredients(text: String): List<RecipeIngredient> {
        val lines = text.lines().map { it.trim() }
        val start = lines.indexOfFirst { it.startsWith("Zutaten", ignoreCase = true) }
        if (start < 0) return emptyList()

        val out = mutableListOf<RecipeIngredient>()
        // Falls die Zutaten in derselben Zeile beginnen ("Zutaten: 500 g ...").
        lines[start].substringAfter(":", "").trim().takeIf { it.isNotEmpty() }?.let { addIngredient(out, it) }
        for (i in start + 1 until lines.size) {
            val line = lines[i]
            // Leerzeilen (durch stripHtml zwischen den Einträgen) überspringen –
            // NICHT abbrechen, sonst landet nur die erste Zutat in der Liste.
            if (line.isEmpty()) continue
            // Abschnittsmarke (Zubereitung, Portionen, „Das könnte …", Footer …).
            if (INGREDIENT_STOP.any { line.startsWith(it, ignoreCase = true) }) break
            // Prosa-Schutz: ein langer Satz ist keine Zutat, sondern bereits der
            // Zubereitungstext – beendet die Liste auch ohne erkennbare Überschrift.
            if (out.isNotEmpty() && wordCount(line) >= PROSE_WORDS) break
            addIngredient(out, line)
            if (out.size >= MAX_INGREDIENTS) break
        }
        return out
    }

    /** Schritte nach der Zubereitungs-Überschrift bis zu einer Footer-Marke. */
    fun parseSteps(text: String): String {
        val lines = text.lines().map { it.trim() }
        // Überschrift finden, aber Meta-Zeilen ausschließen – „Zubereitungszeit"
        // beginnt mit „Zubereitung", ist aber NICHT die Schritt-Überschrift.
        val start = lines.indexOfFirst { line ->
            STEP_HEADINGS.any { line.startsWith(it, ignoreCase = true) } &&
                META_HEADINGS.none { line.startsWith(it, ignoreCase = true) }
        }
        if (start < 0) return ""

        val sb = StringBuilder()
        for (i in start + 1 until lines.size) {
            val line = lines[i]
            if (STEP_STOP.any { line.startsWith(it, ignoreCase = true) }) break
            if (line.isNotEmpty()) sb.appendLine(line)
            if (sb.length > MAX_STEPS) break
        }
        return sb.toString().trim()
    }

    fun parseServings(text: String): Int =
        SERVINGS.find(text)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it > 0 } ?: DEFAULT_SERVINGS

    /** Schwierigkeit aus einer „Schwierigkeit: …"-Zeile. */
    fun parseDifficulty(text: String): String? = valueAfterLabel(text, "Schwierigkeit")

    /** Zubereitungs-/Arbeitszeit aus der jeweiligen Zeile. */
    fun parsePrepTime(text: String): String? =
        valueAfterLabel(text, "Zubereitungszeit")
            ?: valueAfterLabel(text, "Arbeitszeit")
            ?: valueAfterLabel(text, "Gesamtzeit")

    /**
     * Nährwerte aus einer „Nährwerte:"-/„Kalorien:"-Zeile. Bei der reinen
     * Kalorienzeile wird das Label vorangestellt, damit der Wert – wie die
     * Zeilen der anderen Quellen – selbsterklärend bleibt.
     */
    fun parseNutrition(text: String): String? =
        valueAfterLabel(text, "Nährwert")
            ?: valueAfterLabel(text, "Kalorien")?.let { "Kalorien: $it" }

    /** Wert hinter „Label:" der ersten passenden Zeile (oder null). */
    private fun valueAfterLabel(text: String, label: String): String? =
        text.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith(label, ignoreCase = true) }
            ?.substringAfter(":", "")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    fun pageTitle(html: String): String {
        val raw = TITLE_TAG.find(html)?.groupValues?.get(1)?.let { HtmlText.unescape(it).trim() } ?: ""
        return raw.substringBefore(" - ").substringBefore(" | ").trim()
    }

    fun ogImage(html: String): String? =
        (OG_IMAGE.find(html) ?: OG_IMAGE_REV.find(html))?.groupValues?.get(1)

    /** Macht eine (ggf. root-relative) bella-cucina-URL absolut oder null. */
    fun absolute(href: String): String? {
        val url = when {
            href.startsWith("http") -> href
            href.startsWith("/") -> "$BASE$href"
            else -> "$BASE/$href"
        }
        return url.takeIf { it.startsWith("$BASE/") }
    }

    private fun addIngredient(out: MutableList<RecipeIngredient>, line: String) {
        val ing = IngredientTextParser.parse(line)
        if (ing.name.isNotBlank()) out.add(ing)
    }

    private fun wordCount(line: String): Int = line.split(WHITESPACE).count { it.isNotBlank() }

    private val WHITESPACE = Regex("""\s+""")

    private const val DEFAULT_SERVINGS = 4
    private const val MAX_STEPS = 6000
    private const val MAX_INGREDIENTS = 60

    /** Ab so vielen Wörtern gilt eine Zeile als Fließtext (Zubereitung), nicht als Zutat. */
    private const val PROSE_WORDS = 10

    /** Überschriften, an denen der Zubereitungsteil beginnt (verschiedene Schreibweisen). */
    private val STEP_HEADINGS = listOf("Zubereitung", "Anleitung", "So geht", "So wird", "Schritt")

    /** Meta-Zeilen, die KEINE Schritt-Überschrift sind (obwohl sie ähnlich beginnen). */
    private val META_HEADINGS = listOf(
        "Zubereitungszeit", "Arbeitszeit", "Gesamtzeit", "Portionen", "Schwierigkeit",
        "Nährwert", "Kalorien",
    )

    private val OPTS = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    private val ANCHOR_TITLE = Regex("""<a\b[^>]*href="([^"]+\.php)"[^>]*title="([^"]*)"""", OPTS)
    private val ANCHOR_IMG = Regex("""<a\b[^>]*href="([^"]+\.php)"[^>]*>\s*<img\b[^>]*src="([^"]+)"""", OPTS)
    private val TITLE_TAG = Regex("""<title>(.*?)</title>""", OPTS)
    private val OG_IMAGE = Regex("""<meta[^>]*property="og:image"[^>]*content="([^"]+)"""", OPTS)
    private val OG_IMAGE_REV = Regex("""<meta[^>]*content="([^"]+)"[^>]*property="og:image"""", OPTS)
    private val SERVINGS = Regex("""(?i)Portionen:?\s*(\d+)""")

    private val INGREDIENT_STOP = listOf(
        // Beginn der Zubereitung (verschiedene Überschriften)
        "Zubereitung", "Anleitung", "So geht", "So wird", "Schritt",
        // Meta-Angaben nach der Zutatenliste
        "Portionen", "Schwierigkeit", "Zubereitungszeit", "Arbeitszeit", "Gesamtzeit",
        "Koch-", "Back-", "Nährwert", "Kalorien", "Tipp", "Zeit",
        // Verwandte-Rezepte-/Footer-Blöcke
        "Das könnte", "Auch interessant", "Ähnliche", "Passende", "Weitere Rezepte",
        "Mehr Rezepte", "Diese Rezepte",
    )
    private val STEP_STOP = listOf(
        // Wiederholte Zutaten-/Meta-Karte am Ende NICHT in die Zubereitung ziehen.
        "Zutaten", "Portionen", "Schwierigkeit", "Zubereitungszeit", "Arbeitszeit",
        "Gesamtzeit", "Nährwert", "Kalorien",
        // Verwandte-Rezepte-/Footer-Blöcke
        "Diese Rezepte", "Ähnliche", "Das könnte", "Auch interessant", "Passende",
        "Weitere Rezepte", "Mehr Rezepte", "Kommentar", "Schreibe einen", "Drucken",
        "Bewertung", "Tags", "Kategorie", "Newsletter", "Folge uns", "durchsuchen",
        "Suche", "Impressum", "Datenschutz",
    )
}
