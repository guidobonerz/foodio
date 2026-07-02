package de.drazil.foodio.ui.shopping

import de.drazil.foodio.data.model.Shop
import de.drazil.foodio.data.model.ShoppingItem

/** Gesamter Zustand der Einkaufsliste, den die UI rendert. */
data class ShoppingUiState(
    val items: List<ShoppingItem> = emptyList(),
    val shops: List<Shop> = emptyList(),
    val loading: Boolean = true
) {
    // Einmal beim Erzeugen des Zustands aufgeteilt (statt `get()`-Filter, der
    // bei jedem Zugriff/jeder Recomposition die ganze Liste neu filtern würde).
    val openItems: List<ShoppingItem> = items.filterNot { it.isDone }
    val doneItems: List<ShoppingItem> = items.filter { it.isDone }
    val isEmpty: Boolean get() = items.isEmpty()
}
