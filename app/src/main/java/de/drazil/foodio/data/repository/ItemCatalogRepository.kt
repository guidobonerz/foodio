package de.drazil.foodio.data.repository

import de.drazil.foodio.data.model.PantryItem
import de.drazil.foodio.data.model.RecipeIngredient
import de.drazil.foodio.data.model.ShoppingItem
import io.objectbox.Box
import io.objectbox.BoxStore
import io.objectbox.kotlin.boxFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

/**
 * Zentrale Quelle für Artikelnamen über alle Listen hinweg (Einkauf, Vorrat,
 * Rezeptzutaten). Dient der Auto-Vervollständigung: Tippt der Nutzer einen
 * Namen, werden bereits andernorts verwendete Artikel vorgeschlagen.
 *
 * Die Liste wird bewusst aus den bestehenden Einträgen abgeleitet (keine
 * zusätzliche Tabelle), damit die Vorschläge nie veralten und kein Pflege-
 * oder Sync-Aufwand entsteht.
 */
class ItemCatalogRepository(store: BoxStore) {

    private val shoppingBox: Box<ShoppingItem> = store.boxFor()
    private val pantryBox: Box<PantryItem> = store.boxFor()
    private val ingredientBox: Box<RecipeIngredient> = store.boxFor()

    /**
     * Eindeutige, alphabetisch sortierte Artikelnamen aus allen Listen.
     * Reaktiv – die UI bekommt neue Namen automatisch, sobald irgendwo ein
     * Artikel angelegt wird.
     */
    fun observeNames(): Flow<List<String>> =
        combine(
            shoppingBox.query().build().asFlow(),
            pantryBox.query().build().asFlow(),
            ingredientBox.query().build().asFlow()
        ) { shopping, pantry, ingredients ->
            (shopping.asSequence().map { it.name } +
                pantry.asSequence().map { it.name } +
                ingredients.asSequence().map { it.name })
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase() }
                .sortedWith(String.CASE_INSENSITIVE_ORDER)
                .toList()
        // Trimmen/Deduplizieren/Sortieren über drei Tabellen gehört nicht auf
        // den Main-Thread (dort würde combine sonst beim Sammeln ausgeführt).
        }.flowOn(Dispatchers.Default)
}
