package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.RecipeIngredient

/**
 * Zerlegt Zutaten-Freitext (wie in schema.org `recipeIngredient`) heuristisch in
 * Menge/Einheit/Name, z. B. "250 g Mehl" → (250, GRAMM, "Mehl"). Für Quellen,
 * die Zutaten nicht strukturiert liefern (z. B. bella-cucina über JSON-LD).
 *
 * Best-effort und bewusst tolerant: erkennt führende Zahl (ganz, dezimal mit
 * `,`/`.`, Bruch `1/2`, Unicode-Bruch ½/¼/¾/⅓/⅔, gemischt "1 1/2") und eine
 * darauf folgende bekannte Einheit ([GermanUnits]). Unbekannte Einheiten und
 * der Rest bilden den Namen. Reiner JVM-Code → unit-testbar.
 */
object IngredientTextParser {

    private val FRACTION = Regex("""^(\d+)/(\d+)$""")
    private val INTEGER = Regex("""^\d+$""")
    private val DECIMAL = Regex("""^\d+(?:[.,]\d+)?$""")
    private val INT_WITH_UNICODE = Regex("""^(\d+)([½¼¾⅓⅔])$""")
    private val GLUED_UNIT = Regex("""^(\d+(?:[.,]\d+)?)([a-zA-ZäöüÄÖÜß.]+)$""")
    private val WHITESPACE = Regex("""\s+""")

    private val UNICODE_FRACTIONS = mapOf(
        '½' to 0.5, '¼' to 0.25, '¾' to 0.75, '⅓' to 1.0 / 3.0, '⅔' to 2.0 / 3.0,
    )

    fun parse(raw: String): RecipeIngredient {
        val tokens = raw.trim().split(WHITESPACE).filter { it.isNotBlank() }.toMutableList()
        if (tokens.isEmpty()) {
            return RecipeIngredient(name = "", quantity = 1.0, unit = MeasurementUnit.STUECK.name)
        }

        // Zahl direkt an Einheit geklebt ("80g", "150ml") in zwei Tokens trennen.
        GLUED_UNIT.matchEntire(tokens[0])?.let { m ->
            if (GermanUnits.isUnit(m.groupValues[2])) {
                tokens[0] = m.groupValues[2]
                tokens.add(0, m.groupValues[1])
            }
        }

        var quantity = 1.0
        var hasQuantity = false

        val firstValue = numericValue(tokens.first())
        if (firstValue != null) {
            quantity = firstValue
            hasQuantity = true
            val firstWasInteger = INTEGER.matches(tokens.first())
            tokens.removeAt(0)
            // Gemischte Zahl: "1 1/2" → 1.5
            if (firstWasInteger && tokens.isNotEmpty()) {
                FRACTION.matchEntire(tokens.first())?.let { m ->
                    quantity += m.groupValues[1].toDouble() / m.groupValues[2].toDouble()
                    tokens.removeAt(0)
                }
            }
        }

        var unit = MeasurementUnit.STUECK
        if (tokens.isNotEmpty()) {
            GermanUnits.parse(tokens.first())?.let {
                unit = it
                tokens.removeAt(0)
            }
        }

        val name = tokens.joinToString(" ").trim()
        return RecipeIngredient(
            name = name,
            quantity = if (hasQuantity && quantity > 0.0) quantity else 1.0,
            unit = unit.name,
        )
    }

    /** Numerischer Wert eines Tokens oder `null`, wenn es keine Zahl ist. */
    private fun numericValue(token: String): Double? {
        FRACTION.matchEntire(token)?.let {
            val d = it.groupValues[2].toDouble()
            return if (d != 0.0) it.groupValues[1].toDouble() / d else null
        }
        INT_WITH_UNICODE.matchEntire(token)?.let {
            return it.groupValues[1].toDouble() + (UNICODE_FRACTIONS[it.groupValues[2][0]] ?: 0.0)
        }
        if (token.length == 1) UNICODE_FRACTIONS[token[0]]?.let { return it }
        if (DECIMAL.matches(token)) return token.replace(',', '.').toDouble()
        return null
    }
}
