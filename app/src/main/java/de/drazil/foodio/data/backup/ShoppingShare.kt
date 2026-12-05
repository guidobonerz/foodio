package de.drazil.foodio.data.backup

import de.drazil.foodio.data.model.ShoppingItem
import de.drazil.foodio.data.repository.ShoppingRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Serialisierbares Format zum Teilen der Einkaufsliste (z. B. per Bluetooth).
 * Wie [RecipeBackup] bewusst von den ObjectBox-Entities getrennt. Das Feld
 * heißt `shoppingItems` und kollidiert damit nicht mit `recipes` aus
 * [RecipeBackup] – ein geteiltes JSON darf beides enthalten, jeder Import
 * liest nur seinen Teil.
 */
@Serializable
data class ShoppingShare(
    val schemaVersion: Int = 1,
    val shoppingItems: List<ShoppingItemDto> = emptyList(),
)

@Serializable
data class ShoppingItemDto(
    val name: String = "",
    val quantity: Double = 1.0,
    val unit: String = "STUECK",
    /** Name des zugeordneten Shops; null/fehlend = ohne Shop. */
    val shop: String? = null,
    /** Zustände (kommagetrennte enum.names von IngredientCondition). */
    val conditions: String? = null,
    /** Inhalt eines Gebindes (z. B. 0,75 Liter je Flasche). */
    val contentQuantity: Double? = null,
    val contentUnit: String? = null,
    val isNonFood: Boolean = false,
)

/**
 * Export/Import der **offenen** Einkaufsliste zum Teilen mit einem anderen
 * Gerät. Kennt selbst kein ObjectBox – die Persistenz läuft über das
 * [ShoppingRepository].
 */
class ShoppingShareManager(private val repo: ShoppingRepository) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    /** Offene Artikel als JSON, oder `null`, wenn die Liste leer ist. */
    fun export(): String? {
        val items = repo.getOpenItems()
        if (items.isEmpty()) return null
        return json.encodeToString(
            ShoppingShare(
                shoppingItems = items.map {
                    ShoppingItemDto(
                        name = it.name,
                        quantity = it.quantity,
                        unit = it.unit,
                        shop = it.shopTarget?.name,
                        conditions = it.conditions,
                        contentQuantity = it.contentQuantity,
                        contentUnit = it.contentUnit,
                        isNonFood = it.isNonFood,
                    )
                },
            ),
        )
    }

    /**
     * Hängt die geteilten Artikel an die Einkaufsliste an (Merge). Steht ein
     * Artikel mit gleichem Namen und gleicher Einheit schon offen auf der
     * Liste, wird er als Duplikat übersprungen. Shops werden über den Namen
     * wiederverwendet bzw. neu angelegt. Wirft bei ungültigem JSON.
     */
    fun import(content: String): ImportResult {
        val share = json.decodeFromString<ShoppingShare>(content)
        val seen = repo.getOpenItems().map { itemKey(it.name, it.unit) }.toMutableSet()

        var imported = 0
        var skipped = 0
        share.shoppingItems.forEach { dto ->
            val name = dto.name.trim()
            if (name.isEmpty()) return@forEach
            if (!seen.add(itemKey(name, dto.unit))) {
                skipped++
                return@forEach
            }
            val content = dto.contentQuantity?.takeIf { it > 0 && dto.contentUnit != null }
            repo.upsertItem(
                ShoppingItem(
                    name = name,
                    quantity = dto.quantity.takeIf { it > 0 } ?: 1.0,
                    unit = dto.unit,
                    conditions = dto.conditions,
                    contentQuantity = content,
                    contentUnit = content?.let { dto.contentUnit },
                    isNonFood = dto.isNonFood,
                ),
                shopId = dto.shop?.let(repo::findOrCreateShop),
            )
            imported++
        }
        return ImportResult(imported = imported, skipped = skipped)
    }

    private fun itemKey(name: String, unit: String): String = "${name.trim().lowercase()}|$unit"
}
