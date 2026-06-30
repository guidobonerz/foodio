package de.drazil.foodio.data.model

import io.objectbox.annotation.Entity
import io.objectbox.annotation.Id

/**
 * Ein Ding, das der Nutzer „zu Hause" hat (Vorrat) – mit Menge und Einheit,
 * analog zum Einkaufs-Artikel. Solche Einträge werden beim Übernehmen von
 * Rezept-Zutaten standardmäßig NICHT auf die Einkaufsliste gesetzt; der
 * Abgleich erfolgt über den Namen (siehe docs/modules.md).
 */
@Entity
data class PantryItem(
    @Id var id: Long = 0,
    var name: String = "",
    var quantity: Double = 1.0,
    var unit: String = MeasurementUnit.STUECK.name,
    /** Zustände (kommagetrennte enum.names von [IngredientCondition], Mehrfachauswahl). */
    var conditions: String? = null,
    var createdAt: Long = System.currentTimeMillis()
) {
    /** Komfort-Einheit als Enum. */
    val measurementUnit: MeasurementUnit
        get() = MeasurementUnit.fromName(unit)

    /** Zustände als Enum-Liste (leer, wenn keiner gesetzt ist). */
    val conditionList: List<IngredientCondition>
        get() = IngredientCondition.parse(conditions)
}
