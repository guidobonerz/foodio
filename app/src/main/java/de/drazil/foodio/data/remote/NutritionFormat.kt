package de.drazil.foodio.data.remote

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Wandelt Nährwert-Angaben aus JSON in eine lesbare deutsche Zeile um, z. B.
 * „Kalorien: 250 kcal · Fett: 10 g · Eiweiß: 12 g". Bedient zwei Lieferanten:
 * das schema.org-`NutritionInformation`-Objekt im JSON-LD ([JsonLdRecipeParser])
 * und das – unverifizierte – `nutrition`-Feld der chefkoch-API ([ChefkochMapper]);
 * die Schlüssellisten decken beide Vokabulare ab.
 *
 * Bewusst tolerant: Nährwerte sind überall optional („wenn vorhanden"), daher
 * liefert jede unbekannte Form schlicht `null` statt eines Fehlers.
 */
object NutritionFormat {

    /** Anzeige-Label je Nährwert mit den bekannten Schlüssel-Schreibweisen. */
    private val FIELDS: List<Pair<String, List<String>>> = listOf(
        "Kalorien" to listOf("calories", "kcalories", "kcal", "energy"),
        "Fett" to listOf("fatcontent", "fat"),
        "Kohlenhydrate" to listOf("carbohydratecontent", "carbohydrates", "carbohydrate"),
        "davon Zucker" to listOf("sugarcontent", "sugar"),
        "Eiweiß" to listOf("proteincontent", "protein"),
        "Ballaststoffe" to listOf("fibercontent", "fibre", "fiber"),
    )

    /**
     * Baut aus [el] die Nährwert-Zeile, oder `null`, wenn keine (verwertbaren)
     * Angaben vorliegen. Akzeptiert das Objekt auch in einem Array verpackt.
     */
    fun fromJson(el: JsonElement?): String? {
        val obj = unwrap(el) ?: return null
        // Schlüssel case-insensitiv nachschlagen – die Schreibweisen variieren.
        val values = obj.entries
            .mapNotNull { (key, value) -> primitive(value)?.let { key.lowercase() to it } }
            .toMap()
        val parts = FIELDS.mapNotNull { (label, keys) ->
            keys.firstNotNullOfOrNull { values[it] }
                ?.let { "$label: ${withUnit(label, it)}" }
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString(SEPARATOR)
    }

    private fun unwrap(el: JsonElement?): JsonObject? = when (el) {
        is JsonObject -> el
        is JsonArray -> el.firstNotNullOfOrNull { it as? JsonObject }
        else -> null
    }

    private fun primitive(el: JsonElement): String? =
        (el as? JsonPrimitive)?.content
            ?.let(HtmlText::unescape)?.trim()
            ?.takeIf { it.isNotBlank() && it != "null" }

    /**
     * Nackte Zahlen bekommen ihre Einheit angehängt (kcal bzw. g); das
     * schema.org-Wort „calories" wird durch das hier übliche „kcal" ersetzt.
     * Werte, die bereits eine Einheit tragen („10 g"), bleiben unverändert.
     */
    private fun withUnit(label: String, raw: String): String {
        val value = raw.replace(CALORIES_WORD, "kcal").trim()
        if (!NUMBER_ONLY.matches(value)) return value
        val number = value.replace(',', '.').toDoubleOrNull()
        val text = if (number != null && number % 1.0 == 0.0) number.toInt().toString() else value
        return if (label == "Kalorien") "$text kcal" else "$text g"
    }

    const val SEPARATOR = " · "

    private val NUMBER_ONLY = Regex("""\d+([.,]\d+)?""")
    private val CALORIES_WORD = Regex("""(?i)\bcalories?\b""")
}
