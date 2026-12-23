package de.drazil.foodio.ui.shopping

import de.drazil.foodio.data.model.IngredientCondition
import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.Shop
import de.drazil.foodio.data.model.ShoppingItem

/**
 * Unveränderliche, anzeigefertige Zeile der Einkaufsliste. Bewusst kein
 * ObjectBox-Entity in der UI: alle `val`-Felder machen die Klasse für Compose
 * stabil (Zeilen werden bei unveränderten Daten übersprungen), und die
 * ToOne-Auflösung des Shops passiert einmal im ViewModel statt bei jeder
 * Recomposition auf dem Main-Thread. Einheiten/Zustände bleiben hier Enums –
 * ihre lokalisierten Labels löst erst die UI auf, damit ein Sprachwechsel
 * keine veralteten Texte im ViewModel zurücklässt.
 */
data class ShoppingRowUi(
    val id: Long,
    val name: String,
    val isDone: Boolean,
    /** Menge in [unit] (z. B. 1 Flasche). */
    val quantity: Double,
    val unit: MeasurementUnit,
    /** Inhalt eines Gebindes (z. B. 0,75), null wenn keiner hinterlegt ist. */
    val contentQuantity: Double?,
    /** Maßeinheit des Gebinde-Inhalts, null ohne Inhalt. */
    val contentUnit: MeasurementUnit?,
    /** Zustände (z. B. frisch, gehackt), leer ohne Zustände. */
    val conditions: List<IngredientCondition>,
    val shopName: String?,
    /** Non-Food-Artikel – steht innerhalb seiner Gruppe im Non-Food-Abschnitt. */
    val isNonFood: Boolean,
)

/** Wandelt ein Entity in die anzeigefertige Zeile um (läuft off-main). */
fun ShoppingItem.toRowUi(): ShoppingRowUi = ShoppingRowUi(
    id = id,
    name = name,
    isDone = isDone,
    quantity = quantity,
    unit = measurementUnit,
    contentQuantity = contentQuantity,
    contentUnit = contentMeasurementUnit,
    conditions = conditionList,
    shopName = shopTarget?.name,
    isNonFood = isNonFood,
)

/**
 * Abschnitt der Einkaufsliste: alle offenen Artikel eines Shops (analog zu den
 * Etappen eines Rezepts). [shopName] == null sammelt Artikel ohne Shop-Zuordnung;
 * dieser Abschnitt steht ohne Kopfzeile vor den Shop-Abschnitten. Innerhalb
 * jeder Gruppe stehen Lebensmittel zuerst, Non-Food-Artikel folgen unter einer
 * eigenen Unterüberschrift.
 */
data class ShopGroupUi(
    val shopName: String?,
    val foodItems: List<ShoppingRowUi>,
    val nonFoodItems: List<ShoppingRowUi>,
)

/**
 * Gruppiert offene Artikel nach Shop: ohne Shop zuerst, dann Shops alphabetisch;
 * innerhalb jeder Gruppe getrennt nach Lebensmitteln und Non-Food.
 */
fun List<ShoppingRowUi>.toShopGroups(): List<ShopGroupUi> =
    groupBy { it.shopName }
        .map { (shopName, items) ->
            val (nonFood, food) = items.partition { it.isNonFood }
            ShopGroupUi(shopName, foodItems = food, nonFoodItems = nonFood)
        }
        .sortedWith(compareBy({ it.shopName != null }, { it.shopName?.lowercase() }))

/** Der Abschnitt (Lebensmittel oder Non-Food eines Shops), in dem der Artikel steht. */
fun List<ShopGroupUi>.sectionOf(itemId: Long): List<ShoppingRowUi> =
    asSequence()
        .flatMap { sequenceOf(it.foodItems, it.nonFoodItems) }
        .firstOrNull { section -> section.any { it.id == itemId } }
        .orEmpty()

/**
 * Verschiebt einen Artikel an die Stelle eines anderen. Das geht nur innerhalb
 * desselben Abschnitts – Shop und Non-Food ändert man im Bearbeiten-Panel;
 * sonst bleibt die Liste unverändert.
 */
fun List<ShopGroupUi>.moveItem(fromId: Long, toId: Long): List<ShopGroupUi> =
    map { group ->
        group.copy(
            foodItems = group.foodItems.moved(fromId, toId),
            nonFoodItems = group.nonFoodItems.moved(fromId, toId),
        )
    }

private fun List<ShoppingRowUi>.moved(fromId: Long, toId: Long): List<ShoppingRowUi> {
    val from = indexOfFirst { it.id == fromId }
    val to = indexOfFirst { it.id == toId }
    if (from < 0 || to < 0) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}

/** Gesamter Zustand der Einkaufsliste, den die UI rendert. */
data class ShoppingUiState(
    val openItems: List<ShoppingRowUi> = emptyList(),
    /** Offene Artikel nach Shop gruppiert – so rendert die Liste. */
    val openGroups: List<ShopGroupUi> = emptyList(),
    val doneItems: List<ShoppingRowUi> = emptyList(),
    val shops: List<Shop> = emptyList(),
    val loading: Boolean = true
) {
    val isEmpty: Boolean get() = openItems.isEmpty() && doneItems.isEmpty()
}
