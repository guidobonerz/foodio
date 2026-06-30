package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.MeasurementUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests für die Etappen-Ableitung und Zutaten-Gruppierung beim Portal-Import. */
class PortalStageDeriverTest {

    private fun section(name: String?, text: String) = PortalStageDeriver.Section(name, text)

    @Test
    fun `ingredient headers split ingredients into stages`() {
        val lines = listOf(
            "Für den Teig:", "500 g Mehl", "1 Päckchen Hefe",
            "Für den Belag:", "200 g Tomaten",
        )
        val d = PortalStageDeriver.derive(lines, emptyList())

        assertTrue(d.recipeIngredients.isEmpty())
        assertEquals(listOf("Für den Teig", "Für den Belag"), d.stages.map { it.title })
        assertEquals(listOf("Mehl", "Hefe"), d.stages[0].ingredients.map { it.name })
        assertEquals(MeasurementUnit.GRAMM.name, d.stages[0].ingredients[0].unit)
        assertEquals(listOf("Tomaten"), d.stages[1].ingredients.map { it.name })
    }

    @Test
    fun `ingredients before the first header stay on recipe level`() {
        val lines = listOf("1 Prise Salz", "Für die Soße:", "200 ml Sahne")
        val d = PortalStageDeriver.derive(lines, emptyList())

        assertEquals(listOf("Salz"), d.recipeIngredients.map { it.name })
        assertEquals(1, d.stages.size)
        assertEquals("Für die Soße", d.stages[0].title)
        assertEquals(listOf("Sahne"), d.stages[0].ingredients.map { it.name })
    }

    @Test
    fun `section steps are matched to ingredient groups by title`() {
        val lines = listOf("Für den Sauerteig:", "100 g Mehl", "Für den Hauptteig:", "500 g Mehl")
        val sections = listOf(
            section("Hauptteig", "Alles kneten."),
            section("Sauerteig", "Mehl und Wasser mischen."),
        )
        val d = PortalStageDeriver.derive(lines, sections)

        assertEquals("Mehl und Wasser mischen.", d.stages[0].steps) // Sauerteig
        assertEquals("Alles kneten.", d.stages[1].steps)            // Hauptteig
    }

    @Test
    fun `without groups two named sections become step-only stages`() {
        val lines = listOf("500 g Mehl", "2 Eier")
        val sections = listOf(section("Vorbereitung", "Ofen vorheizen."), section("Backen", "45 Min. backen."))
        val d = PortalStageDeriver.derive(lines, sections)

        assertEquals(2, d.recipeIngredients.size) // bleiben auf Rezept-Ebene
        assertEquals(listOf("Vorbereitung", "Backen"), d.stages.map { it.title })
        assertTrue(d.stages.all { it.ingredients.isEmpty() })
    }

    @Test
    fun `a single unnamed section yields no stages`() {
        val lines = listOf("500 g Mehl")
        val sections = listOf(section(null, "Alles verrühren und backen."))
        val d = PortalStageDeriver.derive(lines, sections)

        assertTrue(d.stages.isEmpty())
        assertEquals("Alles verrühren und backen.", d.recipeSteps)
        assertEquals(1, d.recipeIngredients.size)
    }

    @Test
    fun `unmatched section text is appended to recipe steps, not lost`() {
        val lines = listOf("Für den Teig:", "500 g Mehl")
        val sections = listOf(
            section(null, "Tipp: kalt servieren."),
            section("Ganz andere Überschrift", "Schritt ohne passende Gruppe."),
        )
        val d = PortalStageDeriver.derive(lines, sections)

        assertEquals(1, d.stages.size)
        assertTrue(d.recipeSteps.contains("Tipp: kalt servieren."))
        assertTrue(d.recipeSteps.contains("Schritt ohne passende Gruppe."))
    }
}
