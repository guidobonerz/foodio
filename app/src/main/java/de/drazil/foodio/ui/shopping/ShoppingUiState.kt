package de.drazil.foodio.ui.shopping

import de.drazil.foodio.data.model.MeasurementUnit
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
    /** Fertiger Untertitel-Anfang: Menge und Einheit (z. B. „1 Flasche"). */
    val quantityLabel: String,
    /** Inhalt eines Gebindes (z. B. 0,75), null wenn keiner hinterlegt ist. */
    val contentQuantity: Double?,
    /** Maßeinheit des Gebinde-Inhalts, null ohne Inhalt. */
    val contentUnit: MeasurementUnit?,
    /** Zustände, fertig formatiert (z. B. „frisch, gehackt"), null ohne Zustände. */
    val conditionsLabel: String?,
    val shopName: String?,
)

/** Wandelt ein Entity in die anzeigefertige Zeile um (läuft off-main). */
fun ShoppingItem.toRowUi(): ShoppingRowUi {
    val conditions = conditionList
    return ShoppingRowUi(
        id = id,
        name = name,
        isDone = isDone,
        quantityLabel = "${formatQuantity(quantity)} ${measurementUnit.label}",
        contentQuantity = contentQuantity,
        contentUnit = contentMeasurementUnit,
        conditionsLabel = conditions.takeIf { it.isNotEmpty() }?.joinToString(", ") { it.label },
        shopName = shopTarget?.name,
    )
}

/**
 * Abschnitt der Einkaufsliste: alle offenen Artikel eines Shops (analog zu den
 * Etappen eines Rezepts). [shopName] == null sammelt Artikel ohne Shop-Zuordnung;
 * dieser Abschnitt steht ohne Kopfzeile vor den Shop-Abschnitten.
 */
data class ShopGroupUi(
    val shopName: String?,
    val items: List<ShoppingRowUi>,
)

/** Gruppiert offene Artikel nach Shop: ohne Shop zuerst, dann Shops alphabetisch. */
fun List<ShoppingRowUi>.toShopGroups(): List<ShopGroupUi> =
    groupBy { it.shopName }
        .map { (shopName, items) -> ShopGroupUi(shopName, items) }
        .sortedWith(compareBy({ it.shopName != null }, { it.shopName?.lowercase() }))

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
