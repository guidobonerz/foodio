package de.drazil.foodio.data.model

import io.objectbox.annotation.Entity
import io.objectbox.annotation.Id
import io.objectbox.relation.ToOne

/**
 * Eine Zutat eines [Recipe]. Wiederverwendung der [MeasurementUnit]-Struktur
 * wie beim Einkaufs-Artikel: Die Einheit wird als String (`enum.name`)
 * gespeichert, damit neue Einheiten ohne Migration ergänzbar bleiben.
 */
@Entity
data class RecipeIngredient(
    @Id var id: Long = 0,
    var name: String = "",
    var quantity: Double = 1.0,
    var unit: String = MeasurementUnit.STUECK.name,
    /**
     * Alternative Bezeichnungen/Zutaten, **kommagetrennt** gespeichert (z. B.
     * „Butter" mit Alternative „Margarine"). Beim Übernehmen aus Rezepten gilt die
     * Zutat auch dann als vorhanden, wenn der Vorrat statt des Namens eine ihrer
     * Alternativen führt.
     *
     * **Nullable**, weil ObjectBox für Zutaten, die VOR dem Hinzufügen dieses
     * Feldes gespeichert wurden, `null` über den Konstruktor durchreicht – ein
     * `String`-Nichtnull-Parameter würde dann beim Lesen mit NPE abbrechen.
     */
    var alternatives: String? = null,
    /**
     * Zustände der Zutat (kommagetrennte enum.names von [IngredientCondition],
     * Mehrfachauswahl). Nullable aus demselben Grund wie [alternatives]; `null`
     * bzw. leer ⇒ kein Zustand.
     */
    var conditions: String? = null,
    /**
     * Inhalt **eines** Gebindes, wenn [unit] keine Maßeinheit ist (z. B.
     * 1 Flasche à 0,75 Liter ⇒ contentQuantity = 0.75, contentUnit = LITER).
     * Null, wenn nicht angegeben oder [unit] selbst eine Maßeinheit ist.
     */
    var contentQuantity: Double? = null,
    /** Maßeinheit des Gebinde-Inhalts (nur [MeasurementUnit.MEASURE]). */
    var contentUnit: String? = null
) {
    /** Zugehöriges Rezept. Von ObjectBox verwaltet. */
    lateinit var recipe: ToOne<Recipe>

    /**
     * Optionale Etappe, zu der diese Zutat gehört. Ist die Relation leer
     * (`stage.target == null`, `stageId == 0`), ist es eine Zutat direkt am
     * Rezept. [recipe] bleibt in beiden Fällen gesetzt, damit das Übernehmen auf
     * die Einkaufsliste (Abfrage über `recipeId`) alle Zutaten findet.
     */
    lateinit var stage: ToOne<RecipeStage>

    /** Komfort-Einheit als Enum. */
    val measurementUnit: MeasurementUnit
        get() = MeasurementUnit.fromName(unit)

    /** Inhalts-Einheit als Enum, oder null wenn kein Inhalt hinterlegt ist. */
    val contentMeasurementUnit: MeasurementUnit?
        get() = contentUnit?.let { MeasurementUnit.fromName(it) }

    /** Zustände als Enum-Liste (leer, wenn keiner gesetzt ist). */
    val conditionList: List<IngredientCondition>
        get() = IngredientCondition.parse(conditions)

    /** Alternativen als bereinigte Liste (leer, wenn keine gesetzt sind). */
    val alternativeNames: List<String>
        get() = alternatives?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
}
