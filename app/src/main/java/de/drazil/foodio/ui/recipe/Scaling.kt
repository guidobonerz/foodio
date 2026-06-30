package de.drazil.foodio.ui.recipe

import de.drazil.foodio.data.model.RecipeIngredient
import kotlin.math.round

/**
 * Skaliert die Menge dieser Zutat von [base] auf [target] Portionen. Die
 * [base]-Portionen werden auf mindestens 1 angehoben, um eine Division durch 0
 * (oder durch alte Datensätze ohne Portionsangabe) zu vermeiden. Das Ergebnis
 * wird auf zwei Nachkommastellen gerundet, damit keine krummen Werte wie
 * 0.33333 auf der Einkaufsliste oder im Rezept landen.
 *
 * Es wird eine Kopie zurückgegeben; die ursprüngliche Zutat bleibt unverändert.
 * Die von ObjectBox verwaltete [RecipeIngredient.recipe]-Relation wird dabei
 * nicht benötigt (die skalierte Kopie dient nur Anzeige und Übernahme).
 */
fun RecipeIngredient.scaledTo(base: Int, target: Int): RecipeIngredient {
    val safeBase = base.coerceAtLeast(1)
    val safeTarget = target.coerceAtLeast(1)
    if (safeTarget == safeBase) return this
    val scaled = quantity * safeTarget / safeBase
    return copy(quantity = round(scaled * 100) / 100)
}
