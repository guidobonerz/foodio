package de.drazil.foodio.ui.recipe

import com.mohamedrejeb.ksoup.entities.KsoupEntities
import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.RecipeIngredient
import de.drazil.foodio.ui.common.formatQuantity

/**
 * Mengen-Platzhalter für den Zubereitungstext: Im Editor kann statt einer festen
 * Zahl ein Verweis auf eine Zutat gesetzt werden (`{{Zutatname}}`). Beim Anzeigen
 * wird der Platzhalter durch die auf die gewählten Portionen skalierte Menge
 * ersetzt – so ändern sich die Mengen im Text mit, wenn die Portionen angepasst
 * werden. Gespeichert wird nur der Roh-Token (Teil des Steps-HTML), es ist keine
 * Modelländerung nötig; Backup/QR/Druck reichen ihn unverändert durch.
 */

// Token-Form: {{Name}}. Der Name darf keine geschweiften Klammern enthalten.
// Auch die schließenden Klammern escapen – Androids ICU-Regex weist ein
// nacktes „}" (Quantor-Syntax) sonst mit PatternSyntaxException ab.
private val PLACEHOLDER_REGEX = Regex("""\{\{\s*([^{}]+?)\s*\}\}""")

/** Baut den im Editor eingefügten Platzhalter-Token für eine Zutat. */
fun amountPlaceholder(name: String): String = "{{${name.trim()}}}"

/**
 * Ersetzt alle Mengen-Platzhalter in [steps] durch die auf [portions] skalierte
 * Menge der namensgleichen Zutat (getrimmt, ohne Groß-/Kleinschreibung),
 * geschrieben als „Zahl Einheit Zutatname" (z. B. `{{Banane}}` ⇒ „3 Stück
 * Banane"). Ohne passende Zutat bleibt der Name als Text stehen.
 *
 * Ob der ersetzte Wert als HTML (`<b>…</b>`) oder als Klartext eingesetzt wird,
 * richtet sich nach dem Format von [steps] – dieselbe Heuristik wie
 * [de.drazil.foodio.ui.components.loadSteps], damit Klartext-Rezepte nicht
 * versehentlich als HTML interpretiert werden.
 */
fun substituteAmounts(
    steps: String,
    ingredients: List<RecipeIngredient>,
    base: Int,
    portions: Int,
    // Löst den lokalisierten Anzeigenamen einer Einheit auf – die Funktion
    // selbst ist bewusst Context-frei (reine String-Verarbeitung).
    unitLabel: (MeasurementUnit) -> String,
): String {
    if (steps.isEmpty()) return steps
    val isHtml = steps.contains('<') && steps.contains('>')
    // Der Rich-Text-Editor speichert geschweifte Klammern als HTML-Entities
    // (`&lbrace;`/`&rbrace;` bzw. `&lcub;`/`&rcub;`/numerisch). Vor dem Suchen
    // zurückwandeln, sonst findet das Regex die Token in HTML-Rezepten nie.
    val normalized = if (isHtml) decodeBraceEntities(steps) else steps
    if (!normalized.contains("{{")) return steps
    return PLACEHOLDER_REGEX.replace(normalized) { match ->
        // Der Zutatname im Token ist – wie der übrige Text – HTML-kodiert
        // (z. B. „Pfefferk&ouml;rner"). Vor dem Abgleich vollständig dekodieren,
        // sonst scheitert der Namensvergleich an Umlauten/Sonderzeichen.
        val rawName = if (isHtml) {
            KsoupEntities.decodeHtml(match.groupValues[1]).trim()
        } else {
            match.groupValues[1].trim()
        }
        val ingredient = ingredients.firstOrNull {
            it.name.trim().equals(rawName, ignoreCase = true)
        } ?: return@replace if (isHtml) escapeHtml(rawName) else rawName
        val scaled = ingredient.scaledTo(base, portions)
        // Menge, Einheit und Zutatname – der Satz bleibt so auch dann lesbar,
        // wenn der Platzhalter allein im Text steht („Schäle 3 Stück Banane").
        // Der Name kommt aus der Zutat, nicht aus dem Token: So steht immer die
        // gepflegte Schreibweise im Text, egal wie der Verweis getippt wurde.
        val amount = buildString {
            append(formatQuantity(scaled.quantity))
            append(' ')
            append(unitLabel(scaled.measurementUnit))
            append(' ')
            append(ingredient.name.trim())
        }
        // Hervorgehoben, damit die berechnete Menge im Text erkennbar ist.
        if (isHtml) "<b>${escapeHtml(amount)}</b>" else amount
    }
}

private fun escapeHtml(s: String): String =
    s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

/**
 * Wandelt die von KsoupEntities (Rich-Text-Editor) erzeugten Entity-Formen der
 * geschweiften Klammern zurück in `{`/`}`. Nur die Token-Trenner werden dabei
 * dekodiert – der restliche HTML-Text bleibt kodiert, damit `setHtml` ihn
 * korrekt anzeigt.
 */
private fun decodeBraceEntities(s: String): String {
    if (!s.contains('&')) return s
    return s
        .replace("&lbrace;", "{").replace("&lcub;", "{")
        .replace("&#123;", "{").replace("&#x7b;", "{").replace("&#x7B;", "{")
        .replace("&rbrace;", "}").replace("&rcub;", "}")
        .replace("&#125;", "}").replace("&#x7d;", "}").replace("&#x7D;", "}")
}
