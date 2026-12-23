package de.drazil.foodio.ui.shopping

import de.drazil.foodio.data.model.MeasurementUnit
import org.junit.Assert.assertEquals
import org.junit.Test

/** Prüft das Umsortieren der Einkaufsliste innerhalb ihrer Abschnitte. */
class ShopGroupSortTest {

    private fun row(id: Long, shop: String? = null, nonFood: Boolean = false) = ShoppingRowUi(
        id = id,
        name = "Artikel $id",
        isDone = false,
        quantity = 1.0,
        unit = MeasurementUnit.STUECK,
        contentQuantity = null,
        contentUnit = null,
        conditions = emptyList(),
        shopName = shop,
        isNonFood = nonFood,
    )

    private val groups = listOf(
        row(1), row(2), row(3),
        row(4, nonFood = true),
        row(5, shop = "REWE"), row(6, shop = "REWE"),
    ).toShopGroups()

    private fun List<ShopGroupUi>.idsOf(id: Long) = sectionOf(id).map { it.id }

    @Test
    fun movesDownAndUpWithinSection() {
        assertEquals(listOf(2L, 3L, 1L), groups.moveItem(1, 3).idsOf(1))
        assertEquals(listOf(3L, 1L, 2L), groups.moveItem(3, 1).idsOf(1))
    }

    @Test
    fun leavesOtherSectionsUntouched() {
        val moved = groups.moveItem(5, 6)
        assertEquals(listOf(6L, 5L), moved.idsOf(5))
        assertEquals(listOf(1L, 2L, 3L), moved.idsOf(1))
    }

    @Test
    fun ignoresMovesAcrossSections() {
        assertEquals(groups, groups.moveItem(1, 4))
        assertEquals(groups, groups.moveItem(1, 5))
    }

    @Test
    fun sectionOfUnknownItemIsEmpty() {
        assertEquals(emptyList<ShoppingRowUi>(), groups.sectionOf(99))
    }
}
