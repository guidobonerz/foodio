package de.drazil.foodio.ui.shopping

import de.drazil.foodio.data.model.Shop
import de.drazil.foodio.data.model.ShoppingItem
import de.drazil.foodio.ui.common.formatQuantity

/**
 * Unveränderliche, anzeigefertige Zeile der Einkaufsliste. Bewusst kein
 * ObjectBox-Entity in der UI: alle `val`-Felder machen die Klasse für Compose
 * stabil (Zeilen werden bei unveränderten Daten übersprungen), und die
 * ToOne-Auflösung des Shops passiert einmal im ViewModel statt bei jeder
 * Recomposition auf dem Main-Thread.
 */
data class ShoppingRowUi(
    val id: Long,
    val name: String,
    val isDone: Boolean,
    /** Fertiger Untertitel: Menge, Einheit und ggf. Zustände. */
    val quantityLabel: String,
    val shopName: String?,
)

/** Wandelt ein Entity in die anzeigefertige Zeile um (läuft off-main). */
fun ShoppingItem.toRowUi(): ShoppingRowUi {
    val conditions = conditionList
    val suffix = if (conditions.isNotEmpty()) "  ·  ${conditions.joinToString(", ") { it.label }}" else ""
    return ShoppingRowUi(
        id = id,
        name = name,
        isDone = isDone,
        quantityLabel = "${formatQuantity(quantity)} ${measurementUnit.label}$suffix",
        shopName = shopTarget?.name,
    )
}

/** Gesamter Zustand der Einkaufsliste, den die UI rendert. */
data class ShoppingUiState(
    val openItems: List<ShoppingRowUi> = emptyList(),
    val doneItems: List<ShoppingRowUi> = emptyList(),
    val shops: List<Shop> = emptyList(),
    val loading: Boolean = true
) {
    val isEmpty: Boolean get() = openItems.isEmpty() && doneItems.isEmpty()
}
