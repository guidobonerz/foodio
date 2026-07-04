package de.drazil.foodio.ui.recipe

import de.drazil.foodio.data.model.IngredientCondition
import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.Recipe
import de.drazil.foodio.data.model.RecipeIngredient
import de.drazil.foodio.data.model.RecipeStage
import de.drazil.foodio.data.remote.HtmlText
import de.drazil.foodio.ui.common.formatQuantity

/**
 * Unveränderliche, anzeigefertige Zeile der Rezeptliste. Kein ObjectBox-Entity
 * in der UI: alle `val`-Felder machen die Klasse für Compose stabil, und das
 * regex-lastige [HtmlText.stripHtml] läuft einmal im ViewModel (off-main) statt
 * beim Rendern. Enthält bewusst **alle** Rezeptfelder – der Detail-Screen nutzt
 * die Listen-Gleichheit als Reload-Trigger; fehlte ein Feld, blieben Änderungen
 * daran dort unbemerkt.
 */
data class RecipeRowUi(
    val id: Long,
    val title: String,
    val steps: String,
    /** Klartext-Vorschau der Zubereitung (HTML entfernt), leer wenn keine Schritte. */
    val stepsPreview: String,
    val imagePath: String?,
    val servings: Int,
    val difficulty: String?,
    val prepTime: String?,
    val sourceUrl: String?,
    /** Lokale Bewertung (1–5 Sterne, 0 = unbewertet). */
    val rating: Int,
)

/** Wandelt ein Entity in die anzeigefertige Zeile um (läuft off-main). */
fun Recipe.toRowUi(): RecipeRowUi = RecipeRowUi(
    id = id,
    title = title,
    steps = steps,
    stepsPreview = if (steps.isNotBlank()) HtmlText.stripHtml(steps) else "",
    imagePath = imagePath,
    servings = servings,
    difficulty = difficulty,
    prepTime = prepTime,
    sourceUrl = sourceUrl,
    rating = rating,
)

/** Zustand der Rezeptliste. */
data class RecipeUiState(
    val recipes: List<RecipeRowUi> = emptyList(),
    val loading: Boolean = true
) {
    val isEmpty: Boolean get() = recipes.isEmpty()
}

/**
 * Ein Rezept samt geladenen Zutaten und Etappen – für Detail- und
 * Bearbeiten-Screen. [ingredients] sind die Zutaten **auf Rezept-Ebene**;
 * Etappen-Zutaten hängen an der jeweiligen [StageWithIngredients].
 */
data class RecipeDetail(
    val recipe: Recipe,
    val ingredients: List<RecipeIngredient>,
    val stages: List<StageWithIngredients> = emptyList(),
) {
    /** Alle Zutaten (Rezept-Ebene + alle Etappen) – z. B. zum Übernehmen. */
    val allIngredients: List<RecipeIngredient>
        get() = ingredients + stages.flatMap { it.ingredients }
}

/** Eine Etappe samt ihrer Zutaten (für die Anzeige im Detail). */
data class StageWithIngredients(
    val stage: RecipeStage,
    val ingredients: List<RecipeIngredient>,
)

/** Bearbeitbarer Zutaten-Eintrag im Formular (Menge als String im Textfeld). */
data class IngredientInput(
    val name: String = "",
    val quantity: String = "1",
    val unit: MeasurementUnit = MeasurementUnit.STUECK,
    val alternatives: String = "",
    val conditions: Set<IngredientCondition> = emptySet(),
    /** Inhalt eines Gebindes (leer = nicht angegeben); nur bei Gebinde-Einheiten. */
    val contentQuantity: String = "",
    val contentUnit: MeasurementUnit = MeasurementUnit.LITER,
)

/** Wandelt eine gespeicherte Zutat in einen bearbeitbaren Formular-Eintrag um. */
fun RecipeIngredient.toInput(): IngredientInput =
    IngredientInput(
        name = name,
        quantity = formatQuantity(quantity),
        unit = measurementUnit,
        alternatives = alternatives.orEmpty(),
        conditions = conditionList.toSet(),
        contentQuantity = contentQuantity?.let(::formatQuantity).orEmpty(),
        contentUnit = contentMeasurementUnit ?: MeasurementUnit.LITER,
    )

/** Bearbeitbare Etappe im Formular ([steps] als HTML, [duration] optional). */
data class StageInput(
    val title: String = "",
    val steps: String = "",
    val duration: String = "",
)

/** Wandelt eine gespeicherte Etappe in einen bearbeitbaren Formular-Eintrag um. */
fun RecipeStage.toInput(): StageInput =
    StageInput(title = title, steps = steps, duration = duration.orEmpty())
