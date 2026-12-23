package de.drazil.foodio.data.model

import io.objectbox.annotation.Entity
import io.objectbox.annotation.Id
import io.objectbox.relation.ToOne

/**
 * Ein Artikel auf der Einkaufsliste. Die Einheit wird als String des
 * [MeasurementUnit]-Enums gespeichert (siehe docs/data-model.md).
 *
 * Hinweis: ObjectBox verlangt für [ToOne] eine eigene `lateinit var` plus
 * die generierte Ziel-ID-Property (`shopId`), die das Plugin beim Build
 * erzeugt. Über [shopTarget] gibt es einen null-sicheren Komfort-Zugriff.
 */
@Entity
data class ShoppingItem(
    @Id var id: Long = 0,
    var name: String = "",
    var quantity: Double = 1.0,
    var unit: String = MeasurementUnit.STUECK.name,
    var imagePath: String? = null,          // relativer Pfad im App-Speicher
    var isDone: Boolean = false,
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
    /** Non-Food-Artikel (z. B. Spülmittel) – wird in der Liste separat gruppiert. */
    var isNonFood: Boolean = false,
    /**
     * Manuelle Reihenfolge innerhalb des Listen-Abschnitts (ab 1, per Drag-and-drop
     * vergeben). 0 = noch nicht einsortiert; solche Artikel stehen oben, neueste zuerst.
     */
    var sortOrder: Int = 0,
    var createdAt: Long = System.currentTimeMillis()
) {
    /** Optionale Shop-Zuordnung. Wird von ObjectBox verwaltet. */
    lateinit var shop: ToOne<Shop>

    /** Komfort-Einheit als Enum. */
    val measurementUnit: MeasurementUnit
        get() = MeasurementUnit.fromName(unit)

    /** Inhalts-Einheit als Enum, oder null wenn kein Inhalt hinterlegt ist. */
    val contentMeasurementUnit: MeasurementUnit?
        get() = contentUnit?.let { MeasurementUnit.fromName(it) }

    /** Zustände als Enum-Liste (leer, wenn keiner gesetzt ist). */
    val conditionList: List<IngredientCondition>
        get() = IngredientCondition.parse(conditions)

    /** Null-sicherer Zugriff auf den zugeordneten Shop. */
    var shopTarget: Shop?
        get() = if (::shop.isInitialized) shop.target else null
        set(value) {
            if (::shop.isInitialized) shop.target = value
        }
}
