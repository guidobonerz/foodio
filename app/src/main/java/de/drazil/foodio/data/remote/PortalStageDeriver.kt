package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.RecipeIngredient

/**
 * Leitet aus einem Portal-Rezept **Etappen** ab und gruppiert die Zutaten – rein,
 * netzunabhängig und damit unit-testbar. Zwei Signale werden genutzt:
 *
 * 1. **Zutaten-Gruppenüberschriften** in der Zutatenliste (z. B. „Für den Teig:",
 *    „Für die Füllung", „For the dough"). Folgende Zeilen bilden die Zutaten der
 *    jeweiligen Etappe; Zeilen vor der ersten Überschrift bleiben auf Rezept-Ebene.
 * 2. **Benannte Schritt-Abschnitte** (schema.org `HowToSection`). Ihr Text wird –
 *    nach Titel – der passenden Zutaten-Etappe als Schritte zugeordnet; ohne
 *    Zutatengruppen werden ab zwei Abschnitten reine Schritt-Etappen abgeleitet.
 *
 * Lässt sich keine Gliederung erkennen, bleibt alles auf Rezept-Ebene (Verhalten
 * wie zuvor). Bewusst tolerant; die Heuristik darf lieber nichts gruppieren als
 * falsch gruppieren.
 */
object PortalStageDeriver {

    /** Ein (ggf. benannter) Schritt-Abschnitt aus den Zubereitungsanweisungen. */
    data class Section(val name: String?, val text: String)

    /** Ergebnis: Zutaten/Schritte auf Rezept-Ebene plus abgeleitete Etappen. */
    data class Derived(
        val recipeIngredients: List<RecipeIngredient>,
        val recipeSteps: String,
        val stages: List<RemoteStage>,
    )

    fun derive(ingredientLines: List<String>, sections: List<Section>): Derived {
        // 1. Zutaten anhand von Gruppenüberschriften aufteilen.
        val recipeLevel = mutableListOf<String>()
        val groups = mutableListOf<Group>()
        var current: Group? = null
        for (raw in ingredientLines) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val header = headerTitle(line)
            when {
                header != null -> Group(header).also { groups.add(it); current = it }
                current == null -> recipeLevel.add(line)
                else -> current!!.lines.add(line)
            }
        }

        val named = sections.filter { !it.name.isNullOrBlank() }
        val unnamedSteps = sections.filter { it.name.isNullOrBlank() }
            .joinToString("\n\n") { it.text }
            .trim()
        val recipeIngredients = recipeLevel.mapNotNull(::toIngredient)

        // 2a. Zutatengruppen vorhanden → Etappen aus den Gruppen, Schritte per Titel zuordnen.
        if (groups.isNotEmpty()) {
            val usedSections = HashSet<Int>()
            val stages = groups.map { group ->
                val matchIdx = named.indexOfFirstUnused(usedSections) { titlesMatch(it.name!!, group.title) }
                val steps = if (matchIdx >= 0) {
                    usedSections.add(matchIdx)
                    named[matchIdx].text
                } else {
                    ""
                }
                RemoteStage(
                    title = group.title,
                    steps = steps,
                    ingredients = group.lines.mapNotNull(::toIngredient),
                )
            }
            // Nicht zugeordnete Abschnitte gehen nicht verloren: an die Rezept-Schritte anhängen.
            val leftover = named.filterIndexed { i, _ -> i !in usedSections }.joinToString("\n\n") { it.text }
            val steps = listOf(unnamedSteps, leftover).filter { it.isNotBlank() }.joinToString("\n\n")
            return Derived(recipeIngredients, steps, stages)
        }

        // 2b. Keine Gruppen, aber mehrere benannte Abschnitte → reine Schritt-Etappen.
        if (named.size >= 2) {
            val stages = named.map { RemoteStage(title = it.name!!.trim(), steps = it.text) }
            return Derived(recipeIngredients, unnamedSteps, stages)
        }

        // 2c. Keine Gliederung erkennbar → alles auf Rezept-Ebene.
        val allSteps = sections.joinToString("\n\n") { it.text }.trim()
        return Derived(recipeIngredients, allSteps, emptyList())
    }

    private class Group(val title: String) {
        val lines: MutableList<String> = mutableListOf()
    }

    private fun toIngredient(line: String): RecipeIngredient? =
        IngredientTextParser.parse(line).takeIf { it.name.isNotBlank() }

    /** Überschriftstitel der Zeile oder `null`, wenn es keine Gruppenüberschrift ist. */
    private fun headerTitle(line: String): String? {
        if (STARTS_WITH_QTY.containsMatchIn(line)) return null
        val looksLikeHeader = line.endsWith(":") || FUR_FOR.containsMatchIn(line)
        if (!looksLikeHeader) return null
        // Sehr lange Zeilen sind eher Fließtext als Überschrift.
        if (line.length > MAX_HEADER_LEN) return null
        return line.removeSuffix(":").trim().ifEmpty { null }
    }

    /** Grob: teilen sich Abschnitts- und Gruppentitel einen aussagekräftigen Begriff? */
    private fun titlesMatch(a: String, b: String): Boolean {
        val na = normalizeTitle(a)
        val nb = normalizeTitle(b)
        if (na.isEmpty() || nb.isEmpty()) return false
        if (na == nb || na.contains(nb) || nb.contains(na)) return true
        val tokensB = nb.split(" ").filter { it.length > 3 }.toSet()
        return na.split(" ").any { it.length > 3 && it in tokensB }
    }

    private fun normalizeTitle(s: String): String =
        s.lowercase()
            .replace(NON_LETTERS, " ")
            .split(WHITESPACE)
            .filter { it.isNotBlank() && it !in STOPWORDS }
            .joinToString(" ")
            .trim()

    private inline fun List<Section>.indexOfFirstUnused(used: Set<Int>, predicate: (Section) -> Boolean): Int {
        for (i in indices) if (i !in used && predicate(this[i])) return i
        return -1
    }

    private const val MAX_HEADER_LEN = 60
    private val NON_LETTERS = Regex("[^a-zäöüß ]")
    private val WHITESPACE = Regex("""\s+""")
    private val STARTS_WITH_QTY = Regex("""^\s*(\d|½|¼|¾|⅓|⅔)""")
    private val FUR_FOR = Regex("""^(für|for)\b""", RegexOption.IGNORE_CASE)
    private val STOPWORDS = setOf(
        "für", "for", "the", "den", "die", "das", "der", "zubereitung", "zutaten", "schritt", "step",
    )
}
