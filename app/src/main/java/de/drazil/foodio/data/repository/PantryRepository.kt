package de.drazil.foodio.data.repository

import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.PantryItem
import de.drazil.foodio.data.model.PantryItem_
import de.drazil.foodio.data.model.Shop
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
    private val shopBox: Box<Shop> = store.boxFor()

    fun observePantry(): Flow<List<PantryItem>> =
        box.query()
            .order(PantryItem_.name)
            .build()
            .asFlow()

    fun getItem(id: Long): PantryItem? = box.get(id)

    /**
     * Legt einen Vorrat-Eintrag an oder aktualisiert ihn. Gibt die ID zurück.
     * Die bestehende Shop-Zuordnung des Eintrags bleibt unverändert.
     */
    fun upsertItem(item: PantryItem): Long = box.put(item)

    /** Wie [upsertItem], setzt zusätzlich die Shop-Zuordnung (null = keiner). */
    fun upsertItem(item: PantryItem, shopId: Long?): Long {
        item.shopTarget = shopId?.let { shopBox.get(it) }
        return box.put(item)
    }

    fun deleteItem(id: Long) = box.remove(id)

    /**
     * Löst die Zuordnung eines Shops auf allen Vorrat-Einträgen – nötig,
     * bevor der Shop selbst gelöscht wird (siehe ShoppingRepository.deleteShop).
     */
    fun clearShopReferences(shopId: Long) {
        val referencing = box.query(PantryItem_.shopId.equal(shopId)).build().use { it.find() }
        referencing.forEach { it.shopTarget = null }
        box.put(referencing)
    }

    /**
     * Verbucht eine gekaufte Menge auf allen Vorrat-Einträgen mit gleichem
     * Namen (Abgleich wie beim Rezept-Übernehmen: getrimmt, ohne Groß-/
     * Kleinschreibung). [add] = true addiert (Artikel abgehakt), false zieht
     * wieder ab (Abhaken zurückgenommen); unter 0 fällt der Vorrat nie.
     * Einträge, deren Einheit nicht zur gekauften passt, bleiben unverändert.
     *
     * Ist der Artikel beim Abhaken **noch nicht im Vorrat**, wird er als neuer
     * Eintrag übernommen (Name, Menge, Einheit, [conditions], [shopId] und
     * Gebinde-Inhalt [contentQuantity]/[contentUnit]). Beim Zurücknehmen ohne
     * passenden Eintrag passiert nichts. Ein [shopId] wird auch auf vorhandene
     * Einträge übernommen, die noch keinen Shop haben.
     */
    fun adjustQuantity(
        name: String,
        quantity: Double,
        unit: MeasurementUnit,
        add: Boolean,
        conditions: String? = null,
        shopId: Long? = null,
        contentQuantity: Double? = null,
        contentUnit: String? = null,
        isNonFood: Boolean = false,
    ) {
        val key = name.trim().lowercase()
        if (key.isEmpty() || quantity <= 0) return
        val matches = box.all.filter { it.name.trim().lowercase() == key }
        if (matches.isEmpty()) {
            if (add) {
                val item = PantryItem(
                    name = name.trim(),
                    quantity = quantity,
                    unit = unit.name,
                    conditions = conditions,
                    contentQuantity = contentQuantity,
                    contentUnit = contentUnit,
                    isNonFood = isNonFood,
                )
                item.shopTarget = shopId?.let { shopBox.get(it) }
                box.put(item)
            }
            return
        }
        for (item in matches) {
            val delta = toPantryUnits(item, quantity, unit) ?: continue
            item.quantity = (item.quantity + if (add) delta else -delta).coerceAtLeast(0.0)
            if (shopId != null && item.shopTarget == null) {
                item.shopTarget = shopBox.get(shopId)
            }
            box.put(item)
        }
    }

    /**
     * Rechnet die gekaufte Menge in die Einheit des Vorrat-Eintrags um –
     * direkt (z. B. Gramm → Kilogramm) oder über den Gebinde-Inhalt (z. B.
     * 1,5 Liter bei „Flasche à 0,75 Liter" ⇒ 2 Flaschen). Null, wenn keine
     * Umrechnung möglich ist.
     */
    private fun toPantryUnits(item: PantryItem, quantity: Double, unit: MeasurementUnit): Double? {
        unit.convertTo(quantity, item.measurementUnit)?.let { return it }
        val perPack = item.contentQuantity?.takeIf { it > 0 } ?: return null
        val contentUnit = item.contentMeasurementUnit ?: return null
        val inContentUnit = unit.convertTo(quantity, contentUnit) ?: return null
        return inContentUnit / perPack
    }
}
