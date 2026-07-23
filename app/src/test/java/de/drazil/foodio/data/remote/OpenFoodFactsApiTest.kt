package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.MeasurementUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenFoodFactsApiTest {

    @Test
    fun `einfache menge mit einheit wird geparst`() {
        assertEquals(500.0 to MeasurementUnit.GRAMM, OpenFoodFactsApi.parseQuantity("500 g"))
        assertEquals(400.0 to MeasurementUnit.GRAMM, OpenFoodFactsApi.parseQuantity("400g"))
        assertEquals(1.0 to MeasurementUnit.LITER, OpenFoodFactsApi.parseQuantity("1 L"))
    }

    @Test
    fun `dezimalzahl mit komma wird geparst`() {
        assertEquals(0.75 to MeasurementUnit.LITER, OpenFoodFactsApi.parseQuantity("0,75 l"))
        assertEquals(1.5 to MeasurementUnit.KILOGRAMM, OpenFoodFactsApi.parseQuantity("1.5 kg"))
    }

    @Test
    fun `multipack wird aufsummiert`() {
        assertEquals(9.0 to MeasurementUnit.LITER, OpenFoodFactsApi.parseQuantity("6 x 1,5 L"))
        assertEquals(1200.0 to MeasurementUnit.MILLILITER, OpenFoodFactsApi.parseQuantity("6 × 200 ml"))
    }

    @Test
    fun `unbekannte einheit oder leerer text ergibt null`() {
        assertEquals(null to null, OpenFoodFactsApi.parseQuantity("12 oz"))
        assertEquals(null to null, OpenFoodFactsApi.parseQuantity("Familienpackung"))
        assertEquals(null to null, OpenFoodFactsApi.parseQuantity(null))
        assertEquals(null to null, OpenFoodFactsApi.parseQuantity(""))
    }

    @Test
    fun `anzeigename ergaenzt marke nur wenn sie fehlt`() {
        val withBrand = ScannedProduct("4001234", "Joghurt mild", "Ehrmann", null, null)
        assertEquals("Joghurt mild (Ehrmann)", withBrand.displayName)
        val brandInName = ScannedProduct("4001234", "Ehrmann Joghurt mild", "Ehrmann", null, null)
        assertEquals("Ehrmann Joghurt mild", brandInName.displayName)
        val noBrand = ScannedProduct("4001234", "Joghurt mild", null, null, null)
        assertEquals("Joghurt mild", noBrand.displayName)
    }

    @Test
    fun `non-food wird ueber produkttyp oder kategorien erkannt`() {
        val beauty = ScannedProduct("4001234", "Duschgel", null, null, null, productType = "beauty")
        assertTrue(beauty.isLikelyNonFood)
        // Der Produkttyp der Datenbank hat Vorrang vor den Kategorien.
        val food = ScannedProduct("4001234", "Joghurt", null, null, null, productType = "food", categories = "Hygiene")
        assertFalse(food.isLikelyNonFood)
        val byCategory = ScannedProduct("4001234", "Spülmittel", null, null, null, categories = "Reinigungsmittel")
        assertTrue(byCategory.isLikelyNonFood)
        val unknown = ScannedProduct("4001234", "Joghurt", null, null, null)
        assertFalse(unknown.isLikelyNonFood)
    }

    @Test
    fun `nullwerte statt ausnahme bei kaputten texten`() {
        assertNull(OpenFoodFactsApi.parseQuantity("x g").first)
        assertNull(OpenFoodFactsApi.parseQuantity("ml").first)
    }
}
