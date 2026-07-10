package de.drazil.foodio.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeasurementUnitTest {

    @Test
    fun `gleiche Einheit bleibt unveraendert`() {
        assertEquals(2.5, MeasurementUnit.STUECK.convertTo(2.5, MeasurementUnit.STUECK)!!, 0.0)
        assertEquals(3.0, MeasurementUnit.FLASCHE.convertTo(3.0, MeasurementUnit.FLASCHE)!!, 0.0)
    }

    @Test
    fun `volumen wird umgerechnet`() {
        assertEquals(1500.0, MeasurementUnit.LITER.convertTo(1.5, MeasurementUnit.MILLILITER)!!, 1e-9)
        assertEquals(0.75, MeasurementUnit.MILLILITER.convertTo(750.0, MeasurementUnit.LITER)!!, 1e-9)
    }

    @Test
    fun `gewicht wird umgerechnet`() {
        assertEquals(500.0, MeasurementUnit.KILOGRAMM.convertTo(0.5, MeasurementUnit.GRAMM)!!, 1e-9)
        assertEquals(0.25, MeasurementUnit.GRAMM.convertTo(250.0, MeasurementUnit.KILOGRAMM)!!, 1e-9)
    }

    @Test
    fun `verschiedene groessenarten sind nicht umrechenbar`() {
        assertNull(MeasurementUnit.LITER.convertTo(1.0, MeasurementUnit.GRAMM))
        assertNull(MeasurementUnit.KILOGRAMM.convertTo(1.0, MeasurementUnit.MILLILITER))
    }

    @Test
    fun `gebinde-einheiten haben keinen festen faktor`() {
        assertNull(MeasurementUnit.FLASCHE.convertTo(1.0, MeasurementUnit.LITER))
        assertNull(MeasurementUnit.GRAMM.convertTo(100.0, MeasurementUnit.PACKUNG))
        assertNull(MeasurementUnit.STUECK.convertTo(1.0, MeasurementUnit.BUND))
    }
}
