package de.drazil.foodio.data.repository

import android.content.Context
import de.drazil.foodio.data.model.Recipe
import de.drazil.foodio.data.model.RecipeStage
import de.drazil.foodio.data.remote.PortalFilters
import de.drazil.foodio.data.remote.PortalSearchItem
import de.drazil.foodio.data.remote.RecipeFilters
import de.drazil.foodio.data.remote.RecipeSource
import de.drazil.foodio.data.remote.RemoteRecipe
import de.drazil.foodio.data.remote.SearchOutcome
import de.drazil.foodio.data.remote.SourceInfo
import de.drazil.foodio.util.ImageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Registry + Aggregator des Kochportals: bündelt mehrere [RecipeSource]s, sucht
 * portalübergreifend, filtert best-effort und importiert in die lokale
 * Rezeptverwaltung. Nur diese Repository-Schicht spricht mit den Quellen;
 * persistiert wird ausschließlich über das vorhandene [RecipeRepository]
 * (siehe docs/architecture.md).
 */
class CookingPortalRepository(
    sources: List<RecipeSource>,
    private val recipeRepository: RecipeRepository,
) {

    private val byId: Map<String, RecipeSource> = sources.associateBy { it.id }

    /** Quellen-Infos für die Auswahl im UI (Reihenfolge wie übergeben). */
    fun availableSources(): List<SourceInfo> =
        byId.values.map { SourceInfo(it.id, it.enabled, it.experimental) }

    /**
     * Sucht in den ausgewählten **und aktivierten** Quellen parallel und führt
     * die Treffer zusammen. Fehler einzelner Quellen brechen die Suche nicht ab
     * – sie landen in [SearchOutcome.failedSources]. Anschließend greifen die
     * Filter best-effort (siehe [applyFilters]).
     */
    suspend fun search(
        query: String,
        sourceIds: Set<String>,
        filters: RecipeFilters,
    ): SearchOutcome = coroutineScope {
        val targets = PortalFilters.selectTargets(byId.values.toList(), sourceIds)
        val results = targets.map { source ->
            async {
                runCatching { source.search(query, filters) }
                    .fold(onSuccess = { it to null }, onFailure = { emptyList<PortalSearchItem>() to source.id })
            }
        }.map { it.await() }

        val items = results.flatMap { it.first }
        val failed = results.mapNotNull { it.second }
        SearchOutcome(items = PortalFilters.byRating(items, filters.minRating), failedSources = failed)
    }

    suspend fun loadDetail(sourceId: String, id: String): RemoteRecipe =
        source(sourceId).loadDetail(id)

    /**
     * Importiert [remote] als neues lokales Rezept und gibt dessen ID zurück.
     * Das Bild wird – falls vorhanden – best effort über die Ursprungsquelle
     * geladen; schlägt das fehl, bleibt das Rezept ohne Bild bestehen.
     * Läuft komplett auf dem IO-Dispatcher (die DB-Schreibzugriffe wären sonst
     * auf dem Thread des Aufrufers – im ViewModel: Main).
     */
    suspend fun import(context: Context, remote: RemoteRecipe): Long = withContext(Dispatchers.IO) {
        val recipe = Recipe(
            title = remote.title,
            steps = remote.steps,
            servings = remote.servings.coerceAtLeast(1),
            difficulty = remote.difficulty,
            prepTime = remote.prepTime,
            nutrition = remote.nutrition,
            sourceUrl = remote.sourceUrl,
        )
        // Rezept, Etappen und Zutaten in einer Transaktion: schneller als viele
        // Einzel-Transaktionen und nie ein halb importiertes Rezept.
        recipeRepository.runInTx {
            recipeRepository.upsertRecipe(recipe, remote.ingredients)

            // Abgeleitete Etappen samt gruppierter Zutaten anlegen (Reihenfolge erhalten).
            remote.stages.forEachIndexed { index, st ->
                recipeRepository.addStageWithIngredients(
                    recipe = recipe,
                    stage = RecipeStage(title = st.title, steps = st.steps, position = index),
                    ingredients = st.ingredients,
                )
            }
        }
        val recipeId = recipe.id

        remote.imageUrl?.let { url ->
            runCatching {
                val bytes = source(remote.sourceId).downloadImage(url)
                ImageStore.saveRecipeImage(context, recipeId, bytes)
            }.onSuccess { path ->
                recipe.imagePath = path
                recipeRepository.upsertRecipeMetadata(recipe)
            }
        }
        recipeId
    }

    private fun source(sourceId: String): RecipeSource =
        byId[sourceId] ?: error("Unbekannte Quelle: $sourceId")
}
