package de.drazil.foodio.ui.recipe

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.drazil.foodio.data.backup.ImportResult
import de.drazil.foodio.data.backup.RecipeBackupManager
import de.drazil.foodio.data.model.IngredientCondition
import de.drazil.foodio.data.model.PantryItem
import de.drazil.foodio.data.model.Recipe
import de.drazil.foodio.data.model.RecipeIngredient
import de.drazil.foodio.data.model.RecipeStage
import de.drazil.foodio.data.repository.ItemCatalogRepository
import de.drazil.foodio.data.repository.PantryRepository
import de.drazil.foodio.data.repository.RecipeRepository
import de.drazil.foodio.di.ServiceLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Hält den Zustand des Rezept-Moduls und delegiert an die Repositories.
 * Beobachtet zusätzlich den Vorrat, damit der Übernehmen-Dialog weiß, was
 * bereits zu Hause vorhanden ist. Enthält keine ObjectBox-Typen.
 */
class RecipeViewModel(
    private val repo: RecipeRepository,
    private val pantryRepo: PantryRepository,
    catalog: ItemCatalogRepository,
    private val backupManager: RecipeBackupManager
) : ViewModel() {

    val uiState: StateFlow<RecipeUiState> =
        repo.observeRecipes().map { recipes ->
            RecipeUiState(recipes = recipes.map { it.toRowUi() }, loading = false)
        }.flowOn(Dispatchers.Default).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RecipeUiState()
        )

    /**
     * Vorrat separat vom [uiState]: Nur der Übernehmen-Screen braucht ihn –
     * die Rezeptliste lädt so beim Modulwechsel nicht jedes Mal die komplette
     * Vorratstabelle mit.
     */
    val pantry: StateFlow<List<PantryItem>> =
        pantryRepo.observePantry().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    /**
     * Zähler, der bei jeder Änderung an Zutaten/Etappen erhöht wird. Der
     * Detail-Screen lauscht darauf, um nach einer **im Screen** ausgeführten
     * Aktion (z. B. Etappe oder Zutat löschen) sicher neu zu laden – die
     * Rezept-Stammdaten ändern sich dabei nicht, der [uiState] allein würde den
     * Reload daher nicht auslösen.
     */
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    private fun bumpRevision() = _revision.update { it + 1 }

    /** Zentrale Namensvorschläge (alle Listen) für die Auto-Vervollständigung. */
    val nameSuggestions: StateFlow<List<String>> =
        catalog.observeNames().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    suspend fun loadRecipe(id: Long): RecipeDetail? = withContext(Dispatchers.IO) {
        val recipe = repo.getRecipe(id) ?: return@withContext null
        val stages = repo.getStages(id).map { stage ->
            StageWithIngredients(stage, repo.getStageIngredients(stage.id))
        }
        RecipeDetail(recipe, repo.getRecipeIngredients(id), stages)
    }

    /** Lädt eine einzelne Etappe als Formular-Eingabe (für den Bearbeiten-Screen). */
    suspend fun loadStage(stageId: Long): StageInput? = withContext(Dispatchers.IO) {
        repo.getStage(stageId)?.toInput()
    }

    /** Lädt eine einzelne Zutat eines Abschnitts als Formular-Eingabe. */
    suspend fun loadIngredient(recipeId: Long, stageId: Long, index: Int): IngredientInput? =
        withContext(Dispatchers.IO) {
            sectionIngredients(recipeId, stageId).getOrNull(index)?.toInput()
        }

    fun saveRecipe(
        id: Long,
        title: String,
        steps: String,
        servings: Int,
        ingredients: List<IngredientInput>
    ) = viewModelScope.launch(Dispatchers.IO) {
        val existing = if (id != 0L) repo.getRecipe(id) else null
        val recipe = (existing ?: Recipe()).apply {
            this.id = id
            this.title = title.trim()
            this.steps = steps.trim()
            this.servings = servings.coerceAtLeast(1)
        }
        repo.upsertRecipe(recipe, ingredients.toEntities())
    }

    /**
     * Fügt eine Zutat hinzu ([index] < 0) oder ersetzt die Zutat an [index] im
     * Abschnitt [stageId] (0 = Rezept-Ebene, sonst die jeweilige Etappe).
     * Unterscheidet sich [targetStageId] beim Bearbeiten vom [stageId], wird die
     * Zutat in den Ziel-Abschnitt **verschoben** (z. B. von der Rezept-Ebene in
     * eine Etappe). Lädt die betroffenen Abschnitte frisch und speichert sie neu.
     */
    fun addOrUpdateIngredient(
        recipeId: Long,
        stageId: Long,
        index: Int,
        input: IngredientInput,
        targetStageId: Long = stageId,
    ) = viewModelScope.launch(Dispatchers.IO) {
        val recipe = repo.getRecipe(recipeId) ?: return@launch
        when {
            index < 0 -> addToSection(recipe, targetStageId, input)
            targetStageId == stageId -> replaceInSection(recipe, stageId, index, input)
            else -> {
                removeFromSection(recipe, stageId, index)
                addToSection(recipe, targetStageId, input)
            }
        }
        repo.bumpRecipe(recipeId)
        bumpRevision()
    }

    /** Entfernt die Zutat an [index] im Abschnitt [stageId] und speichert neu. */
    fun deleteIngredientAt(recipeId: Long, stageId: Long, index: Int) =
        viewModelScope.launch(Dispatchers.IO) {
            val recipe = repo.getRecipe(recipeId) ?: return@launch
            removeFromSection(recipe, stageId, index)
            repo.bumpRecipe(recipeId)
            bumpRevision()
        }

    private fun addToSection(recipe: Recipe, stageId: Long, input: IngredientInput) {
        val stage = if (stageId != 0L) repo.getStage(stageId) ?: return else null
        val list = sectionIngredients(recipe.id, stageId).map { it.toInput() } + input
        repo.replaceIngredients(recipe, stage, list.toEntities())
    }

    private fun replaceInSection(recipe: Recipe, stageId: Long, index: Int, input: IngredientInput) {
        val stage = if (stageId != 0L) repo.getStage(stageId) ?: return else null
        val list = sectionIngredients(recipe.id, stageId).map { it.toInput() }.toMutableList()
        if (index !in list.indices) return
        list[index] = input
        repo.replaceIngredients(recipe, stage, list.toEntities())
    }

    private fun removeFromSection(recipe: Recipe, stageId: Long, index: Int) {
        val stage = if (stageId != 0L) repo.getStage(stageId) ?: return else null
        val list = sectionIngredients(recipe.id, stageId).map { it.toInput() }.toMutableList()
        if (index !in list.indices) return
        list.removeAt(index)
        repo.replaceIngredients(recipe, stage, list.toEntities())
    }

    /** Zutatenliste eines Abschnitts (Rezept-Ebene bei [stageId] == 0). */
    private fun sectionIngredients(recipeId: Long, stageId: Long): List<RecipeIngredient> =
        if (stageId == 0L) repo.getRecipeIngredients(recipeId) else repo.getStageIngredients(stageId)

    /** Etappen des Rezepts als (id, Titel) für die Abschnittsauswahl im Editor. */
    suspend fun loadStageOptions(recipeId: Long): List<Pair<Long, String>> =
        withContext(Dispatchers.IO) { repo.getStages(recipeId).map { it.id to it.title } }

    /**
     * Legt eine Etappe an ([stageId] == 0) oder aktualisiert sie. Neue Etappen
     * werden ans Ende gehängt; die Zutaten der Etappe bleiben unberührt.
     */
    fun addOrUpdateStage(recipeId: Long, stageId: Long, input: StageInput) =
        viewModelScope.launch(Dispatchers.IO) {
            val recipe = repo.getRecipe(recipeId) ?: return@launch
            val existing = if (stageId != 0L) repo.getStage(stageId) else null
            val stage = (existing ?: RecipeStage()).apply {
                this.id = stageId
                this.title = input.title.trim()
                this.steps = input.steps
                this.duration = input.duration.trim().ifEmpty { null }
                if (existing == null) this.position = repo.getStages(recipeId).size
            }
            repo.upsertStage(recipe, stage)
            repo.bumpRecipe(recipeId)
            bumpRevision()
        }

    /** Entfernt eine Etappe inklusive ihrer Zutaten. */
    fun deleteStage(recipeId: Long, stageId: Long) = viewModelScope.launch(Dispatchers.IO) {
        repo.deleteStage(stageId)
        repo.bumpRecipe(recipeId)
        bumpRevision()
    }

    /**
     * Verschiebt eine Etappe um eine Position ([up] = nach oben, sonst nach unten)
     * und schreibt die [RecipeStage.position]-Werte aller Etappen neu.
     */
    fun moveStage(recipeId: Long, stageId: Long, up: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        val recipe = repo.getRecipe(recipeId) ?: return@launch
        val stages = repo.getStages(recipeId).toMutableList()
        val idx = stages.indexOfFirst { it.id == stageId }
        val swapWith = if (up) idx - 1 else idx + 1
        if (idx < 0 || swapWith !in stages.indices) return@launch
        stages[idx] = stages[swapWith].also { stages[swapWith] = stages[idx] }
        stages.forEachIndexed { i, stage -> stage.position = i }
        repo.upsertStages(recipe, stages)
        repo.bumpRecipe(recipeId)
        bumpRevision()
    }

    private fun List<IngredientInput>.toEntities(): List<RecipeIngredient> =
        filter { it.name.isNotBlank() }.map { input ->
            // Gebinde-Inhalt nur übernehmen, wenn die Einheit keine Maßeinheit
            // ist und ein gültiger Wert eingetragen wurde.
            val content = if (!input.unit.isMeasure) {
                input.contentQuantity.toDoubleOrNull()?.takeIf { it > 0 }
            } else null
            RecipeIngredient(
                name = input.name.trim(),
                quantity = input.quantity.toDoubleOrNull()?.takeIf { it > 0 } ?: 1.0,
                unit = input.unit.name,
                contentQuantity = content,
                contentUnit = content?.let { input.contentUnit.name },
                // Alternativen normalisieren: trimmen, Leere/Duplikate raus,
                // kommagetrennt; leer → null (kein „leerer" Eintrag).
                alternatives = input.alternatives.split(',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .joinToString(", ")
                    .ifEmpty { null },
                // Mehrfach-Zustände kommagetrennt speichern (leer ⇒ null).
                conditions = IngredientCondition.serialize(input.conditions)
            )
        }

    /**
     * Speichert nur die Stammdaten eines Rezepts (Titel, Zubereitung,
     * Portionen). Zutaten bleiben unangetastet und werden im Detail gepflegt.
     */
    fun saveRecipeMetadata(
        id: Long,
        title: String,
        steps: String,
        servings: Int
    ) = viewModelScope.launch(Dispatchers.IO) {
        val existing = if (id != 0L) repo.getRecipe(id) else null
        val recipe = (existing ?: Recipe()).apply {
            this.id = id
            this.title = title.trim()
            this.steps = steps.trim()
            this.servings = servings.coerceAtLeast(1)
        }
        repo.upsertRecipeMetadata(recipe)
    }

    fun deleteRecipe(id: Long) = viewModelScope.launch(Dispatchers.IO) {
        repo.deleteRecipe(id)
    }

    /** Setzt die lokale Bewertung (1–5 Sterne, 0 = entfernt) eines Rezepts. */
    fun setRating(id: Long, rating: Int) = viewModelScope.launch(Dispatchers.IO) {
        repo.setRating(id, rating)
    }

    /** Dupliziert ein Rezept (inkl. Etappen, Zutaten und Bildkopie). */
    fun duplicateRecipe(context: Context, id: Long, copySuffix: String) =
        viewModelScope.launch(Dispatchers.IO) {
            repo.duplicateRecipe(context.applicationContext, id, copySuffix)
        }

    /** Serialisiert alle Rezepte nach JSON (für den Export über SAF). */
    suspend fun exportJson(exportedAt: Long): String = withContext(Dispatchers.IO) {
        backupManager.export(exportedAt)
    }

    /** Importiert Rezepte aus JSON (Merge, ohne Duplikate) und gibt das Ergebnis zurück. */
    suspend fun importJson(content: String): ImportResult = withContext(Dispatchers.IO) {
        backupManager.import(content)
    }

    /** Kompaktes JSON eines einzelnen Rezepts (für die QR-Übertragung) oder null. */
    suspend fun exportRecipeJson(recipeId: Long, exportedAt: Long): String? =
        withContext(Dispatchers.IO) { backupManager.exportRecipe(recipeId, exportedAt) }

    fun addToShoppingList(ingredients: List<RecipeIngredient>) =
        viewModelScope.launch(Dispatchers.IO) {
            repo.addToShoppingList(ingredients)
        }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                RecipeViewModel(
                    ServiceLocator.recipeRepository,
                    ServiceLocator.pantryRepository,
                    ServiceLocator.itemCatalogRepository,
                    ServiceLocator.recipeBackupManager
                )
            }
        }
    }
}
