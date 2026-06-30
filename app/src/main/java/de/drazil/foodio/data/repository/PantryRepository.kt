package de.drazil.foodio.data.repository

import de.drazil.foodio.data.model.PantryItem
import de.drazil.foodio.data.model.PantryItem_
import io.objectbox.Box
import io.objectbox.BoxStore
import io.objectbox.kotlin.boxFor
import kotlinx.coroutines.flow.Flow

/**
 * Kapselt den ObjectBox-Zugriff für den „Vorrat zu Hause". Diese Liste steuert,
 * welche Zutaten beim Übernehmen aus Rezepten nicht auf die Einkaufsliste
 * gesetzt werden (Abgleich über den Namen, siehe docs/modules.md).
 */
class PantryRepository(store: BoxStore) {

    private val box: Box<PantryItem> = store.boxFor()

    fun observePantry(): Flow<List<PantryItem>> =
        box.query()
            .order(PantryItem_.name)
            .build()
            .asFlow()

    fun getItem(id: Long): PantryItem? = box.get(id)

    /** Legt einen Vorrat-Eintrag an oder aktualisiert ihn. Gibt die ID zurück. */
    fun upsertItem(item: PantryItem): Long = box.put(item)

    fun deleteItem(id: Long) = box.remove(id)
}
