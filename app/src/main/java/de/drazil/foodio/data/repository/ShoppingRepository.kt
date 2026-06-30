package de.drazil.foodio.data.repository

import de.drazil.foodio.data.model.Shop
import de.drazil.foodio.data.model.ShoppingItem
import de.drazil.foodio.data.model.ShoppingItem_
import de.drazil.foodio.data.model.Shop_
import io.objectbox.Box
import io.objectbox.BoxStore
import io.objectbox.kotlin.boxFor
import kotlinx.coroutines.flow.Flow

/**
 * Kapselt sämtlichen ObjectBox-Zugriff. UI und ViewModel kennen ObjectBox
 * nicht (siehe docs/architecture.md). Liefert reaktive [Flow]s, damit sich
 * die UI automatisch aktualisiert.
 */
class ShoppingRepository(store: BoxStore) {

    private val itemBox: Box<ShoppingItem> = store.boxFor()
    private val shopBox: Box<Shop> = store.boxFor()

    // --- Lesen (reaktiv) -----------------------------------------------------

    fun observeItems(): Flow<List<ShoppingItem>> =
        itemBox.query()
            .order(ShoppingItem_.isDone)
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

    fun deleteShop(shopId: Long) = shopBox.remove(shopId)
}
