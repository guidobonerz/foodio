package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.MeasurementUnit
import org.junit.Assert.assertEquals
import org.junit.Test

/** Heuristisches Zerlegen von Zutaten-Freitext in Menge/Einheit/Name. */
class IngredientTextParserTest {

    @Test
    fun `amount, known unit and name`() {
        val ing = IngredientTextParser.parse("250 g Mehl")
        assertEquals("Mehl", ing.name)
        assertEquals(MeasurementUnit.GRAMM.name, ing.unit)
        assertEquals(250.0, ing.quantity, 0.0)
    }

    @Test
    fun `fraction with unit`() {
        val ing = IngredientTextParser.parse("1/2 TL Salz")
        assertEquals("Salz", ing.name)
        assertEquals(MeasurementUnit.TEELOEFFEL.name, ing.unit)
        assertEquals(0.5, ing.quantity, 1e-9)
    }

    @Test
    fun `mixed number combines integer and fraction`() {
        val ing = IngredientTextParser.parse("1 1/2 EL Zucker")
        assertEquals("Zucker", ing.name)
        assertEquals(MeasurementUnit.ESSLOEFFEL.name, ing.unit)
        assertEquals(1.5, ing.quantity, 1e-9)
    }

    @Test
    fun `unknown unit stays in name with count`() {
        val ing = IngredientTextParser.parse("2 Zehen Knoblauch")
        assertEquals("Zehen Knoblauch", ing.name)
        assertEquals(MeasurementUnit.STUECK.name, ing.unit)
        assertEquals(2.0, ing.quantity, 0.0)
    }

    @Test
    fun `no leading amount defaults to one`() {
        val ing = IngredientTextParser.parse("etwas Pfeffer")
        assertEquals("etwas Pfeffer", ing.name)
        assertEquals(MeasurementUnit.STUECK.name, ing.unit)
        assertEquals(1.0, ing.quantity, 0.0)
    }

    @Test
    fun `decimal with comma`() {
        val ing = IngredientTextParser.parse("0,5 l Wasser")
        assertEquals("Wasser", ing.name)
        assertEquals(MeasurementUnit.LITER.name, ing.unit)
        assertEquals(0.5, ing.quantity, 1e-9)
    }

    @Test
    fun `number glued to unit is split`() {
        val ing = IngredientTextParser.parse("80g frischer Parmesan")
        assertEquals("frischer Parmesan", ing.name)
        assertEquals(MeasurementUnit.GRAMM.name, ing.unit)
        assertEquals(80.0, ing.quantity, 0.0)
    }

    @Test
    fun `number glued to unit milliliter`() {
        val ing = IngredientTextParser.parse("150ml Rotwein")
        assertEquals("Rotwein", ing.name)
        assertEquals(MeasurementUnit.MILLILITER.name, ing.unit)
        assertEquals(150.0, ing.quantity, 0.0)
    }
}
