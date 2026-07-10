package de.drazil.foodio.data.backup

import de.drazil.foodio.data.model.Recipe
import de.drazil.foodio.data.model.RecipeIngredient
import de.drazil.foodio.data.model.RecipeStage
import de.drazil.foodio.data.repository.RecipeRepository
import kotlinx.serialization.json.Json

/**
 * Export/Import des Rezept-Moduls als JSON. Wandelt zwischen ObjectBox-Entities
 * (über das [RecipeRepository]) und den stabilen [RecipeBackup]-DTOs um. Kennt
 * selbst kein ObjectBox – die Persistenz läuft über das Repository.
 */
class RecipeBackupManager(private val repo: RecipeRepository) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // Kompakte Variante (ohne Einrückung/Defaults) für den QR-Code – spart Zeichen,
    // bleibt aber dank ignoreUnknownKeys/Defaults importkompatibel.
    private val compactJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    /** Serialisiert alle Rezepte inkl. Zutaten und Etappen nach JSON. */
    fun export(exportedAt: Long): String =
        json.encodeToString(RecipeBackup(exportedAt = exportedAt, recipes = repo.getAllRecipes().map { it.toDto() }))

    /**
     * Serialisiert **ein** Rezept kompakt (für die Übertragung per QR-Code) oder
     * `null`, wenn es das Rezept nicht (mehr) gibt.
     */
    fun exportRecipe(recipeId: Long, exportedAt: Long): String? {
        val recipe = repo.getRecipe(recipeId) ?: return null
        return compactJson.encodeToString(RecipeBackup(exportedAt = exportedAt, recipes = listOf(recipe.toDto())))
    }

    private fun de.drazil.foodio.data.model.Recipe.toDto(): RecipeDto = RecipeDto(
        title = title,
        steps = steps,
        servings = servings,
        difficulty = difficulty,
        prepTime = prepTime,
        nutrition = nutrition,
        sourceUrl = sourceUrl,
        rating = rating,
        ingredients = repo.getRecipeIngredients(id).map { it.toDto() },
        stages = repo.getStages(id).map { stage ->
            StageDto(
                title = stage.title,
                steps = stage.steps,
                duration = stage.duration,
                ingredients = repo.getStageIngredients(stage.id).map { it.toDto() },
            )
        },
    )

    /**
     * Liest Rezepte aus JSON und hängt neue an den Bestand an (Merge). Ein
     * Rezept gilt als **Duplikat**, wenn schon eines mit gleichem (normalisiertem)
     * Titel existiert – verglichen sowohl gegen den Bestand als auch gegen die
     * bereits in diesem Lauf importierten Rezepte. Duplikate werden übersprungen.
     * Wirft bei ungültigem JSON.
     */
    fun import(content: String): ImportResult {
        val backup = json.decodeFromString<RecipeBackup>(content)
        val seen = repo.getAllRecipes().mapNotNull { normalizeTitle(it.title) }.toMutableSet()

        var imported = 0
        var skipped = 0
        backup.recipes.forEach { dto ->
            val key = normalizeTitle(dto.title)
            if (key != null && key in seen) {
                skipped++
                return@forEach
            }
            val recipe = Recipe(
                title = dto.title,
                steps = dto.steps,
                servings = dto.servings.coerceAtLeast(1),
                difficulty = dto.difficulty,
                prepTime = dto.prepTime,
                nutrition = dto.nutrition,
                sourceUrl = dto.sourceUrl,
                rating = dto.rating.coerceIn(0, 5),
            )
            // Rezept samt Etappen/Zutaten in einer Transaktion (statt einer pro
            // Teilschritt) – schneller und nie ein halb importiertes Rezept.
            repo.runInTx {
                repo.upsertRecipe(recipe, dto.ingredients.map { it.toEntity() })
                dto.stages.forEachIndexed { i, sdto ->
                    val stage = RecipeStage(
                        title = sdto.title,
                        steps = sdto.steps,
                        duration = sdto.duration,
                        position = i,
                    )
                    repo.addStageWithIngredients(recipe, stage, sdto.ingredients.map { it.toEntity() })
                }
            }
            if (key != null) seen.add(key)
            imported++
        }
        return ImportResult(imported = imported, skipped = skipped)
    }

    private fun RecipeIngredient.toDto(): IngredientDto = IngredientDto(
        name = name,
        quantity = quantity,
        unit = unit,
        alternatives = alternatives,
        conditions = conditions,
        contentQuantity = contentQuantity,
        contentUnit = contentUnit,
    )

    private fun IngredientDto.toEntity(): RecipeIngredient = RecipeIngredient(
        name = name,
        quantity = quantity,
        unit = unit,
        alternatives = alternatives,
        conditions = conditions,
        contentQuantity = contentQuantity,
        contentUnit = contentUnit,
    )

    companion object {
        /** Normalisierter Titel-Schlüssel für den Duplikat-Vergleich, oder null bei leer. */
        fun normalizeTitle(title: String): String? =
            title.trim().lowercase().takeIf { it.isNotEmpty() }
    }
}
