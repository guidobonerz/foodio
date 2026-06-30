package de.drazil.foodio.ui.shopping

import de.drazil.foodio.data.model.Shop
import de.drazil.foodio.data.model.ShoppingItem

/** Gesamter Zustand der Einkaufsliste, den die UI rendert. */
data class ShoppingUiState(
    val items: List<ShoppingItem> = emptyList(),
    val shops: List<Shop> = emptyList(),
    val loading: Boolean = true
) {
    val openItems: List<ShoppingItem> get() = items.filter { !it.isDone }
    val doneItems: List<ShoppingItem> get() = items.filter { it.isDone }
    val isEmpty: Boolean get() = items.isEmpty()
}
