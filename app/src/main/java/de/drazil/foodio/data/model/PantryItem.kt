package de.drazil.foodio.data.model

import io.objectbox.annotation.Entity
import io.objectbox.annotation.Id
import io.objectbox.relation.ToOne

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
    /**
     * Inhalt **eines** Gebindes, wenn [unit] keine Maßeinheit ist (z. B.
     * 1 Flasche à 0,75 Liter ⇒ contentQuantity = 0.75, contentUnit = LITER).
     * Null, wenn nicht angegeben oder [unit] selbst eine Maßeinheit ist.
     */
    var contentQuantity: Double? = null,
    /** Maßeinheit des Gebinde-Inhalts (nur [MeasurementUnit.MEASURE]). */
    var contentUnit: String? = null,
    /** Non-Food-Eintrag (z. B. Spülmittel) – wird in der Liste separat gruppiert. */
    var isNonFood: Boolean = false,
    var createdAt: Long = System.currentTimeMillis()
) {
    /** Optionale Shop-Zuordnung (wo man den Artikel nachkauft). */
    lateinit var shop: ToOne<Shop>

    /** Komfort-Einheit als Enum. */
    val measurementUnit: MeasurementUnit
        get() = MeasurementUnit.fromName(unit)

    /** Null-sicherer Zugriff auf den zugeordneten Shop (analog [ShoppingItem]). */
    var shopTarget: Shop?
        get() = if (::shop.isInitialized) shop.target else null
        set(value) {
            if (::shop.isInitialized) shop.target = value
        }

    /** Inhalts-Einheit als Enum, oder null wenn kein Inhalt hinterlegt ist. */
    val contentMeasurementUnit: MeasurementUnit?
        get() = contentUnit?.let { MeasurementUnit.fromName(it) }

    /** Zustände als Enum-Liste (leer, wenn keiner gesetzt ist). */
    val conditionList: List<IngredientCondition>
        get() = IngredientCondition.parse(conditions)
}
