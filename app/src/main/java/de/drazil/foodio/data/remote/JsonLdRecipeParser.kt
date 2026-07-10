package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.RecipeIngredient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Reiner, netzunabhängiger Parser für schema.org/Recipe-Daten im JSON-LD-Block
 * (`<script type="application/ld+json">`). Die vier neueren Quellen
 * (kochbar.de, daskochrezept.de, essen-und-trinken.de, marcelpaa.com) sind
 * SEO-getriebene Seiten und betten Rezepte für Googles Recipe-Rich-Results als
 * JSON-LD ein. Dieser eine Parser bedient daher alle vier – deutlich robuster
 * als die fragilen Textmarken-Parser (vgl. [BellaCucinaParser]).
 *
 * Bewusst tolerant gegenüber den vielen JSON-LD-Varianten:
 * - Mehrere `ld+json`-Blöcke; das Recipe-Objekt kann direkt, in einem Array oder
 *   in einem `@graph` stecken; `@type` ist String **oder** Array.
 * - `recipeInstructions`: String (HTML), Liste von Strings, `HowToStep`-Objekte
 *   oder `HowToSection` mit verschachtelten Schritten.
 * - `image` / Autor / Yield in mehreren Schreibweisen.
 *
 * Fällt für Titel/Bild auf `<title>` bzw. `og:image` zurück, falls das JSON-LD
 * sie nicht führt. Liefert `null`, wenn die Seite kein Recipe-JSON-LD enthält –
 * die aufrufende Quelle wirft dann einen sprechenden Fehler.
 */
object JsonLdRecipeParser {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** Parst die [html]-Seite; [sourceId]/[id] werden in das Ergebnis durchgereicht. */
    fun parse(html: String, sourceId: String, id: String): RemoteRecipe? {
        val recipe = ldJsonBlocks(html)
            .mapNotNull { runCatching { json.parseToJsonElement(it) }.getOrNull() }
            .firstNotNullOfOrNull { findRecipe(it) }
            ?: return null

        val title = recipe.str("name")?.let(HtmlText::unescape)?.trim().orEmptyOr(pageTitle(html))

        // Zutaten + Schritt-Abschnitte an den Etappen-Deriver geben: Etappen
        // ableiten und Zutaten gruppieren (z. B. „Für den Teig" / „Für die Füllung").
        val ingredientLines = recipe.stringList("recipeIngredient", "ingredients")
        val sections = parseSections(recipe["recipeInstructions"])
        val derived = PortalStageDeriver.derive(ingredientLines, sections)

        return RemoteRecipe(
            sourceId = sourceId,
            id = id,
            title = title,
            servings = parseYield(recipe["recipeYield"]),
            steps = derived.recipeSteps,
            imageUrl = parseImage(recipe["image"]) ?: ogImage(html),
            ingredients = derived.recipeIngredients,
            difficulty = recipe.str("difficulty"),
            prepTime = prepTime(recipe),
            nutrition = NutritionFormat.fromJson(recipe["nutrition"]),
            stages = derived.stages,
        )
    }

    // --- Recipe-Objekt finden -------------------------------------------------

    /** Sucht rekursiv ein Objekt mit `@type` „Recipe" (auch in Array/`@graph`). */
    private fun findRecipe(el: JsonElement): JsonObject? = when (el) {
        is JsonObject -> when {
            isType(el["@type"], "Recipe") -> el
            else -> el["@graph"]?.let(::findRecipe)
        }
        is JsonArray -> el.firstNotNullOfOrNull(::findRecipe)
        else -> null
    }

    /** `@type` kann ein String oder ein Array von Strings sein. */
    private fun isType(type: JsonElement?, wanted: String): Boolean = when (type) {
        is JsonPrimitive -> type.content.equals(wanted, ignoreCase = true)
        is JsonArray -> type.any { it is JsonPrimitive && it.content.equals(wanted, ignoreCase = true) }
        else -> false
    }

    // --- Feld-Extraktion ------------------------------------------------------

    private fun parseYield(el: JsonElement?): Int {
        val raw = when (el) {
            is JsonPrimitive -> el.content
            is JsonArray -> el.firstNotNullOfOrNull { (it as? JsonPrimitive)?.content }
            else -> null
        } ?: return DEFAULT_SERVINGS
        return INT.find(raw)?.value?.toIntOrNull()?.takeIf { it > 0 } ?: DEFAULT_SERVINGS
    }

    private fun parseImage(el: JsonElement?): String? = when (el) {
        is JsonPrimitive -> el.content.takeIf { it.startsWith("http") }
        is JsonObject -> el.str("url")
        is JsonArray -> el.firstNotNullOfOrNull { parseImage(it) }
        else -> null
    }

    /**
     * Zerlegt `recipeInstructions` in Abschnitte. Benannte `HowToSection`s werden
     * eigene [PortalStageDeriver.Section]s (Kandidaten für Etappen); lose Schritte
     * (Strings/`HowToStep`) landen in einem unbenannten Abschnitt (Rezept-Ebene).
     */
    private fun parseSections(el: JsonElement?): List<PortalStageDeriver.Section> {
        val sections = mutableListOf<PortalStageDeriver.Section>()
        val loose = mutableListOf<String>()
        fun flushLoose() {
            if (loose.isNotEmpty()) {
                sections.add(PortalStageDeriver.Section(null, loose.joinToString("\n").trim()))
                loose.clear()
            }
        }

        fun sectionOf(obj: JsonObject) {
            val buf = mutableListOf<String>()
            collectSteps(obj["itemListElement"], buf)
            sections.add(PortalStageDeriver.Section(obj.str("name"), buf.joinToString("\n").trim()))
        }

        when (el) {
            is JsonPrimitive -> cleanStep(el.content)?.let { loose.add(it) }
            is JsonArray -> el.forEach { item ->
                if (item is JsonObject && item["itemListElement"] != null) {
                    flushLoose()
                    sectionOf(item)
                } else {
                    collectSteps(item, loose)
                }
            }
            is JsonObject -> if (el["itemListElement"] != null) sectionOf(el) else collectSteps(el, loose)
            else -> {}
        }
        flushLoose()
        return sections
    }

    private fun collectSteps(el: JsonElement?, out: MutableList<String>) {
        when (el) {
            is JsonPrimitive -> cleanStep(el.content)?.let(out::add)
            is JsonArray -> el.forEach { collectSteps(it, out) }
            is JsonObject -> when {
                // HowToSection: enthält selbst eine Schrittliste.
                el["itemListElement"] != null -> collectSteps(el["itemListElement"], out)
                else -> el.str("text")?.let(::cleanStep)?.let(out::add)
            }
            else -> {}
        }
    }

    /** Tags entfernen und das Leerzeichen vor Satzzeichen tilgen, das beim
     *  Ersetzen von Inline-Tags (`<b>`, `<a>`) durch Leerzeichen entsteht. */
    private fun cleanStep(raw: String): String? =
        HtmlText.stripHtml(raw).replace(SPACE_BEFORE_PUNCT, "$1").trim().takeIf { it.isNotBlank() }

    /** Gesamtzeit bevorzugt; sonst Vorbereitungs-/Kochzeit. ISO-8601 → „1 Std. 30 Min.". */
    private fun prepTime(recipe: JsonObject): String? =
        (recipe.str("totalTime") ?: recipe.str("prepTime") ?: recipe.str("cookTime"))
            ?.let(::formatDuration)

    /** Wandelt eine ISO-8601-Dauer („PT1H30M") in lesbaren deutschen Text. */
    private fun formatDuration(iso: String): String? {
        val m = ISO_DURATION.matchEntire(iso.trim()) ?: return iso.takeIf { it.isNotBlank() }
        val h = m.groupValues[1].toIntOrNull() ?: 0
        val min = m.groupValues[2].toIntOrNull() ?: 0
        return when {
            h > 0 && min > 0 -> "$h Std. $min Min."
            h > 0 -> "$h Std."
            min > 0 -> "$min Min."
            else -> null
        }
    }

    // --- HTML-Fallbacks (Titel/Bild) -----------------------------------------

    private fun pageTitle(html: String): String =
        TITLE_TAG.find(html)?.groupValues?.get(1)
            ?.let { HtmlText.unescape(it).trim() }
            ?.substringBefore(" - ")?.substringBefore(" | ")?.trim()
            .orEmpty()

    private fun ogImage(html: String): String? =
        (OG_IMAGE.find(html) ?: OG_IMAGE_REV.find(html))?.groupValues?.get(1)

    // --- JSON-LD-Blöcke aus dem HTML ziehen ----------------------------------

    private fun ldJsonBlocks(html: String): List<String> =
        LD_JSON.findAll(html).map { it.groupValues[1].trim() }.toList()

    // --- kleine JSON-Helfer ---------------------------------------------------

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() && it != "null" }

    /** Sammelt String-Einträge der ersten vorhandenen Array-Property. */
    private fun JsonObject.stringList(vararg keys: String): List<String> {
        val arr = keys.firstNotNullOfOrNull { this[it] as? JsonArray } ?: return emptyList()
        return arr.mapNotNull { (it as? JsonPrimitive)?.content?.let(HtmlText::unescape)?.trim() }
            .filter { it.isNotBlank() }
    }

    private fun String?.orEmptyOr(fallback: String): String =
        this?.takeIf { it.isNotBlank() } ?: fallback

    private const val DEFAULT_SERVINGS = 4

    private val OPTS = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    private val LD_JSON =
        Regex("""<script[^>]*type="application/ld\+json"[^>]*>(.*?)</script>""", OPTS)
    private val TITLE_TAG = Regex("""<title>(.*?)</title>""", OPTS)
    private val OG_IMAGE = Regex("""<meta[^>]*property="og:image"[^>]*content="([^"]+)"""", OPTS)
    private val OG_IMAGE_REV = Regex("""<meta[^>]*content="([^"]+)"[^>]*property="og:image"""", OPTS)
    private val ISO_DURATION = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""", RegexOption.IGNORE_CASE)
    private val INT = Regex("""\d+""")
    private val SPACE_BEFORE_PUNCT = Regex(""" +([.,;:!?])""")
}
