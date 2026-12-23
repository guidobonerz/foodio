package de.drazil.foodio.data.repository

import de.drazil.foodio.data.model.Shop
import de.drazil.foodio.data.model.ShoppingItem
import de.drazil.foodio.data.model.ShoppingItem_
import de.drazil.foodio.data.model.Shop_
import io.objectbox.Box
import io.objectbox.BoxStore
import io.objectbox.kotlin.boxFor
import io.objectbox.query.OrderFlags
import kotlinx.coroutines.flow.Flow

/**
 * Kapselt sämtlichen ObjectBox-Zugriff. UI und ViewModel kennen ObjectBox
 * nicht (siehe docs/architecture.md). Liefert reaktive [Flow]s, damit sich
 * die UI automatisch aktualisiert.
 */
class ShoppingRepository(private val store: BoxStore) {

    private val itemBox: Box<ShoppingItem> = store.boxFor()
    private val shopBox: Box<Shop> = store.boxFor()

    // --- Lesen (reaktiv) -----------------------------------------------------

    fun observeItems(): Flow<List<ShoppingItem>> =
        itemBox.query()
            .order(ShoppingItem_.isDone)
            // Vor Einführung des Felds gespeicherte Artikel haben null statt 0.
            .order(ShoppingItem_.sortOrder, OrderFlags.NULLS_ZERO)
            .orderDesc(ShoppingItem_.createdAt)
            .build()
            .asFlow()

    fun observeShops(): Flow<List<Shop>> =
        shopBox.query()
            .order(Shop_.name)
            .build()
            .asFlow()

    // --- Lesen (einmalig) ----------------------------------------------------

    fun getItem(id: Long): ShoppingItem? = itemBox.get(id)

    /**
     * Noch nicht abgehakte Artikel (z. B. zum Teilen der Einkaufsliste), in
     * umgekehrter Anzeige-Reihenfolge: Das Zielgerät legt sie nacheinander an
     * und zeigt den neuesten zuerst – so bleibt die Sortierung erhalten.
     */
    fun getOpenItems(): List<ShoppingItem> =
        itemBox.query(ShoppingItem_.isDone.equal(false))
            .order(ShoppingItem_.sortOrder, OrderFlags.DESCENDING or OrderFlags.NULLS_ZERO)
            .order(ShoppingItem_.createdAt)
            .build()
            .use { it.find() }

    fun getShops(): List<Shop> = shopBox.all

    // --- Schreiben: Artikel --------------------------------------------------

    /** Legt einen Artikel an oder aktualisiert ihn. Gibt die ID zurück. */
    fun upsertItem(item: ShoppingItem, shopId: Long?): Long {
        item.shopTarget = shopId?.let { shopBox.get(it) }
        return itemBox.put(item)
    }

    fun setDone(itemId: Long, done: Boolean) {
        val item = itemBox.get(itemId) ?: return
        item.isDone = done
        itemBox.put(item)
    }

    /** Schreibt die manuelle Reihenfolge eines Listen-Abschnitts neu. */
    fun updateSortOrder(orderedIds: List<Long>) = store.runInTx {
        val items = orderedIds.mapNotNull { itemBox.get(it) }
        items.forEachIndexed { index, item -> item.sortOrder = index + 1 }
        itemBox.put(items)
    }

    fun deleteItem(itemId: Long) {
        itemBox.remove(itemId)
        // Hinweis: zugehörige Bilddatei wird später entfernt (siehe docs/images.md)
    }

    fun clearDone() {
        val done = itemBox.query(ShoppingItem_.isDone.equal(true)).build()
        done.use { it.remove() }
    }

    // --- Schreiben: Shops ----------------------------------------------------

    fun upsertShop(shop: Shop): Long = shopBox.put(shop)

    /**
     * Liefert die ID des Shops mit diesem Namen (Groß-/Kleinschreibung egal)
     * oder legt ihn neu an – z. B. für den beim Barcode-Scan gefundenen Laden.
     */
    fun findOrCreateShop(name: String): Long? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val existing = shopBox.all.firstOrNull { it.name.trim().equals(trimmed, ignoreCase = true) }
        return existing?.id ?: shopBox.put(Shop(name = trimmed))
    }

    /**
     * Entfernt einen Shop und löst vorher dessen Zuordnung auf allen
     * Einkaufs-Artikeln – die Artikel selbst bleiben erhalten. Zuordnungen
     * auf Vorrat-Einträgen löst das PantryRepository (gleicher Shop-Stamm).
     */
    fun deleteShop(shopId: Long) {
        val referencing = itemBox.query(ShoppingItem_.shopId.equal(shopId)).build().use { it.find() }
        referencing.forEach { it.shopTarget = null }
        itemBox.put(referencing)
        shopBox.remove(shopId)
    }
}
