package de.drazil.foodio.ui.recipe

import de.drazil.foodio.data.model.IngredientCondition
import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.PantryItem
import de.drazil.foodio.data.model.Recipe
import de.drazil.foodio.data.model.RecipeIngredient
import de.drazil.foodio.data.model.RecipeStage
import de.drazil.foodio.ui.common.formatQuantity

/** Zustand der Rezeptliste inkl. Vorrat (für das Übernehmen der Zutaten). */
data class RecipeUiState(
    val recipes: List<Recipe> = emptyList(),
    val pantry: List<PantryItem> = emptyList(),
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
    val conditions: Set<IngredientCondition> = emptySet()
)

/** Wandelt eine gespeicherte Zutat in einen bearbeitbaren Formular-Eintrag um. */
fun RecipeIngredient.toInput(): IngredientInput =
    IngredientInput(name, formatQuantity(quantity), measurementUnit, alternatives.orEmpty(), conditionList.toSet())

/** Bearbeitbare Etappe im Formular ([steps] als HTML, [duration] optional). */
data class StageInput(
    val title: String = "",
    val steps: String = "",
    val duration: String = "",
)

/** Wandelt eine gespeicherte Etappe in einen bearbeitbaren Formular-Eintrag um. */
fun RecipeStage.toInput(): StageInput =
    StageInput(title = title, steps = steps, duration = duration.orEmpty())
