package de.drazil.foodio.data.repository

import android.content.Context
import de.drazil.foodio.data.model.PantryItem
import de.drazil.foodio.data.model.Recipe
import de.drazil.foodio.data.model.RecipeIngredient
import de.drazil.foodio.data.model.RecipeIngredient_
import de.drazil.foodio.data.model.RecipeStage
import de.drazil.foodio.data.model.RecipeStage_
import de.drazil.foodio.data.model.Recipe_
import de.drazil.foodio.data.model.ShoppingItem
import de.drazil.foodio.util.ImageStore
import io.objectbox.Box
import io.objectbox.BoxStore
import io.objectbox.kotlin.boxFor
import kotlinx.coroutines.flow.Flow

/**
 * Kapselt den ObjectBox-Zugriff für das Rezept-Modul. Kennt zusätzlich die
 * [ShoppingItem]-Box, um ausgewählte Zutaten auf die Einkaufsliste zu
 * übernehmen (siehe docs/modules.md). UI/ViewModel kennen ObjectBox nicht.
 */
class RecipeRepository(private val store: BoxStore) {

    private val recipeBox: Box<Recipe> = store.boxFor()
    private val ingredientBox: Box<RecipeIngredient> = store.boxFor()
    private val stageBox: Box<RecipeStage> = store.boxFor()
    private val shoppingItemBox: Box<ShoppingItem> = store.boxFor()
    private val pantryItemBox: Box<PantryItem> = store.boxFor()

    // --- Lesen ---------------------------------------------------------------

    fun observeRecipes(): Flow<List<Recipe>> =
        recipeBox.query()
            .orderDesc(Recipe_.createdAt)
            .build()
            .asFlow()

    fun getRecipe(id: Long): Recipe? = recipeBox.get(id)

    /** Alle Rezepte (für JSON-Export). */
    fun getAllRecipes(): List<Recipe> = recipeBox.all

    /** Alle Zutaten eines Rezepts (Rezept-Ebene **und** alle Etappen) – z. B. für
     *  das Übernehmen auf die Einkaufsliste. */
    fun getIngredients(recipeId: Long): List<RecipeIngredient> =
        ingredientBox.query(RecipeIngredient_.recipeId.equal(recipeId))
            .build()
            .use { it.find() }

    /** Nur die Zutaten direkt am Rezept (ohne Etappen-Zuordnung, `stageId == 0`). */
    fun getRecipeIngredients(recipeId: Long): List<RecipeIngredient> =
        ingredientBox.query(
            RecipeIngredient_.recipeId.equal(recipeId)
                .and(RecipeIngredient_.stageId.equal(0)),
        ).build().use { it.find() }

    /** Zutaten einer Etappe. */
    fun getStageIngredients(stageId: Long): List<RecipeIngredient> =
        ingredientBox.query(RecipeIngredient_.stageId.equal(stageId))
            .build()
            .use { it.find() }

    /** Etappen eines Rezepts in Reihenfolge ([RecipeStage.position]). */
    fun getStages(recipeId: Long): List<RecipeStage> =
        stageBox.query(RecipeStage_.recipeId.equal(recipeId))
            .order(RecipeStage_.position)
            .build()
            .use { it.find() }

    fun getStage(id: Long): RecipeStage? = stageBox.get(id)

    // --- Schreiben -----------------------------------------------------------

    /**
     * Legt ein Rezept an (id == 0) oder aktualisiert es. Ersetzt **nur die
     * Zutaten auf Rezept-Ebene** (ohne Etappe); Etappen und deren Zutaten bleiben
     * unberührt. Gibt die Rezept-ID zurück.
     */
    fun upsertRecipe(recipe: Recipe, ingredients: List<RecipeIngredient>): Long {
        recipeBox.put(recipe)
        replaceIngredients(recipe, stage = null, ingredients = ingredients)
        return recipe.id
    }

    /**
     * Ersetzt die Zutaten eines Abschnitts: [stage] == null ⇒ Rezept-Ebene
     * (nur `stageId == 0`), sonst die Zutaten genau dieser Etappe. Setzt bei den
     * neuen Zutaten sowohl die Rezept- als auch (falls vorhanden) die
     * Etappen-Relation.
     */
    fun replaceIngredients(recipe: Recipe, stage: RecipeStage?, ingredients: List<RecipeIngredient>) {
        val query = if (stage == null) {
            ingredientBox.query(
                RecipeIngredient_.recipeId.equal(recipe.id)
                    .and(RecipeIngredient_.stageId.equal(0)),
            )
        } else {
            ingredientBox.query(RecipeIngredient_.stageId.equal(stage.id))
        }
        query.build().use { it.remove() }

        ingredients.forEach {
            it.id = 0
            it.recipe.target = recipe
            it.stage.target = stage
        }
        if (ingredients.isNotEmpty()) ingredientBox.put(ingredients)
    }

    /** Legt eine Etappe an (id == 0) oder aktualisiert sie; setzt die Rezept-Relation. */
    fun upsertStage(recipe: Recipe, stage: RecipeStage): Long {
        stage.recipe.target = recipe
        return stageBox.put(stage)
    }

    /**
     * Schreibt mehrere Etappen in **einer** Transaktion (z. B. nach dem
     * Umsortieren) – statt einer Transaktion samt Observer-Benachrichtigung pro
     * Etappe.
     */
    fun upsertStages(recipe: Recipe, stages: List<RecipeStage>) {
        if (stages.isEmpty()) return
        stages.forEach { it.recipe.target = recipe }
        stageBox.put(stages)
    }

    /**
     * Führt [block] in einer einzigen ObjectBox-Transaktion aus. Bündelt
     * zusammengehörige Schreibzugriffe (z. B. Rezept-Import mit Etappen und
     * Zutaten): eine Transaktion statt vieler, eine Observer-Benachrichtigung,
     * und bei einem Fehler bleibt kein halb geschriebener Zustand zurück.
     */
    fun runInTx(block: () -> Unit) = store.runInTx(block)

    /** Legt eine Etappe samt ihrer Zutaten an (für Import/Backup). */
    fun addStageWithIngredients(recipe: Recipe, stage: RecipeStage, ingredients: List<RecipeIngredient>) {
        upsertStage(recipe, stage)
        replaceIngredients(recipe, stage, ingredients)
    }

    /** Entfernt eine Etappe **inklusive ihrer Zutaten**. */
    fun deleteStage(stageId: Long) {
        ingredientBox.query(RecipeIngredient_.stageId.equal(stageId))
            .build()
            .use { it.remove() }
        stageBox.remove(stageId)
    }

    /**
     * Aktualisiert nur die Rezept-Stammdaten (Titel, Portionen, Zubereitung)
     * bzw. legt ein neues Rezept ohne Zutaten an. Bestehende Zutaten bleiben
     * unberührt – sie werden im Detail bearbeitet. Gibt die Rezept-ID zurück.
     */
    fun upsertRecipeMetadata(recipe: Recipe): Long {
        recipeBox.put(recipe)
        return recipe.id
    }

    /**
     * Dupliziert ein Rezept vollständig: Stammdaten, Zutaten auf Rezept-Ebene,
     * alle Etappen samt Zutaten sowie – best effort – die Bilddatei (eigene
     * Kopie, damit Original und Duplikat unabhängig bleiben). Der [copySuffix]
     * (z. B. „(Kopie)") wird an den Titel gehängt; [createdAt] ist neu, das
     * Duplikat erscheint dadurch oben in der Liste. Gibt die neue Rezept-ID
     * zurück, oder null wenn das Original nicht existiert.
     */
    fun duplicateRecipe(context: Context, id: Long, copySuffix: String): Long? {
        val original = recipeBox.get(id) ?: return null
        val copy = Recipe(
            title = "${original.title} $copySuffix".trim(),
            steps = original.steps,
            servings = original.servings,
            difficulty = original.difficulty,
            prepTime = original.prepTime,
            nutrition = original.nutrition,
            sourceUrl = original.sourceUrl,
            rating = original.rating,
        )

        fun RecipeIngredient.copyValues() = RecipeIngredient(
            name = name,
            quantity = quantity,
            unit = unit,
            alternatives = alternatives,
            conditions = conditions,
            contentQuantity = contentQuantity,
            contentUnit = contentUnit,
        )

        // Alles in einer Transaktion – nie ein halb dupliziertes Rezept.
        store.runInTx {
            recipeBox.put(copy)
            replaceIngredients(copy, stage = null, ingredients = getRecipeIngredients(id).map { it.copyValues() })
            getStages(id).forEach { st ->
                val stageCopy = RecipeStage(
                    title = st.title,
                    steps = st.steps,
                    duration = st.duration,
                    position = st.position,
                )
                upsertStage(copy, stageCopy)
                replaceIngredients(copy, stageCopy, getStageIngredients(st.id).map { it.copyValues() })
            }
        }

        // Bilddatei kopieren (Datei-I/O bewusst außerhalb der Transaktion);
        // schlägt das fehl, bleibt das Duplikat einfach ohne Bild.
        original.imagePath?.let { rel ->
            runCatching {
                val src = ImageStore.resolve(context, rel)
                if (src.exists()) {
                    copy.imagePath = ImageStore.saveRecipeImage(context, copy.id, src.readBytes())
                    recipeBox.put(copy)
                }
            }
        }
        return copy.id
    }

    /** Setzt die lokale Bewertung (1–5, 0 = entfernt) eines Rezepts. */
    fun setRating(recipeId: Long, rating: Int) {
        recipeBox.get(recipeId)?.let {
            it.rating = rating.coerceIn(0, 5)
            recipeBox.put(it)
        }
    }

    /**
     * Schreibt das Rezept unverändert erneut, damit der [observeRecipes]-Flow
     * (und damit das neu Laden des Detail-Screens) auch nach Änderungen an
     * Unterelementen (Etappen, Etappen-Zutaten) auslöst.
     */
    fun bumpRecipe(recipeId: Long) {
        recipeBox.get(recipeId)?.let { recipeBox.put(it) }
    }

    fun deleteRecipe(id: Long) {
        ingredientBox.query(RecipeIngredient_.recipeId.equal(id))
            .build()
            .use { it.remove() }
        stageBox.query(RecipeStage_.recipeId.equal(id))
            .build()
            .use { it.remove() }
        recipeBox.remove(id)
    }

    /**
     * Übernimmt die ausgewählten Zutaten als neue Artikel auf die Einkaufsliste.
     * Die Auswahl (was bereits zu Hause vorhanden ist) trifft die UI vorab.
     * Der bevorzugte Shop kommt aus dem Vorrat: Hat ein Eintrag gleichen Namens
     * dort einen Shop hinterlegt, wird er übernommen – so bleibt die
     * Einkaufsliste nach Shops gruppiert.
     */
    fun addToShoppingList(ingredients: List<RecipeIngredient>) {
        if (ingredients.isEmpty()) return
        val pantryShops = pantryItemBox.all
            .filter { it.shopTarget != null }
            .associateBy({ it.name.trim().lowercase() }, { it.shopTarget })
        val items = ingredients.map { ingredient ->
            ShoppingItem(
                name = ingredient.name,
                quantity = ingredient.quantity,
                unit = ingredient.unit,
                conditions = ingredient.conditions,
            ).apply { shopTarget = pantryShops[ingredient.name.trim().lowercase()] }
        }
        shoppingItemBox.put(items)
    }
}
