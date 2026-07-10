package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.Recipe
import de.drazil.foodio.data.model.RecipeIngredient

/**
 * Bildet die [ChefkochRecipeDto]-Daten der API auf die App-Domain ab
 * ([Recipe] + [RecipeIngredient]) und löst die Bild-URL-Vorlage auf.
 *
 * Reines, geräteunabhängiges Mapping – per Unit-Test prüfbar und die einzige
 * Stelle, die das chefkoch-Einheitenvokabular kennt.
 */
object ChefkochMapper {

    /** Default-Portionen, falls die API keine sinnvolle Angabe liefert. */
    private const val DEFAULT_SERVINGS = 4

    /**
     * Setzt eine konkrete Bild-URL aus der `previewImageUrlTemplate` der API
     * zusammen (Platzhalter `<format>`). [format] z. B. `crop-360x240` (Liste)
     * oder `crop-960x640` (Detail/Import). Gibt `null` zurück, wenn keine
     * Vorlage vorhanden ist.
     */
    fun imageUrl(template: String?, format: String): String? =
        template?.takeIf { it.isNotBlank() }?.replace("<format>", format)

    /** Wandelt das Detail-DTO in ein (noch nicht gespeichertes) [Recipe] um. */
    fun toRecipe(dto: ChefkochRecipeDto): Recipe = Recipe(
        title = dto.title.trim(),
        steps = dto.instructions.trim(),
        servings = dto.servings?.takeIf { it > 0 } ?: DEFAULT_SERVINGS,
    )

    /** Schwierigkeit 1–3 → Label, oder null (unbekannt). */
    fun toDifficulty(dto: ChefkochRecipeDto): String? = when (dto.difficulty) {
        1 -> "leicht"
        2 -> "mittel"
        3 -> "anspruchsvoll"
        else -> null
    }

    /** Zubereitungszeit als „N Min.", bevorzugt Vorbereitungs-, sonst Gesamtzeit. */
    fun toPrepTime(dto: ChefkochRecipeDto): String? =
        listOf(dto.preparationTime, dto.totalTime).firstOrNull { it > 0 }?.let { "$it Min." }

    /** Nährwerte als lesbare Zeile, oder null (fehlend bzw. unbekanntes Format). */
    fun toNutrition(dto: ChefkochRecipeDto): String? = NutritionFormat.fromJson(dto.nutrition)

    /** Flacht alle Zutatengruppen zu einer Zutatenliste der App-Domain ab. */
    fun toIngredients(dto: ChefkochRecipeDto): List<RecipeIngredient> =
        dto.ingredientGroups.flatMap { it.ingredients }
            .filter { it.name.isNotBlank() || it.unit.isNotBlank() }
            .map { ing ->
                val mapped = GermanUnits.parse(ing.unit)
                val name = ing.name.trim()
                // Unbekannte, nicht-leere Einheit (z. B. "Prise", "Zehe") nicht
                // verlieren: in den Namen übernehmen, Einheit auf STUECK setzen.
                val displayName = when {
                    mapped != null -> name
                    ing.unit.isBlank() -> name
                    name.isBlank() -> ing.unit.trim()
                    else -> "${ing.unit.trim()} $name"
                }
                RecipeIngredient(
                    name = displayName,
                    quantity = ing.amount.takeIf { it > 0.0 } ?: 1.0,
                    unit = (mapped ?: MeasurementUnit.STUECK).name,
                )
            }
}
