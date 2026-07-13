package de.drazil.foodio.ui.recipe

import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.RecipeIngredient
import org.junit.Assert.assertEquals
import org.junit.Test

/** Prüft die Auflösung der Mengen-Platzhalter im Zubereitungstext. */
class AmountPlaceholdersTest {

    // Deutsche Labels wie in values/strings.xml – ohne Android-Ressourcen im Unit-Test.
    private val germanLabel: (MeasurementUnit) -> String = {
        when (it) {
            MeasurementUnit.GRAMM -> "Gramm"
            MeasurementUnit.STUECK -> "Stück"
            else -> it.name
        }
    }

    private val flour = RecipeIngredient(name = "Mehl", quantity = 500.0, unit = MeasurementUnit.GRAMM.name)
    private val eggs = RecipeIngredient(name = "Eier", quantity = 2.0, unit = MeasurementUnit.STUECK.name)
    private val pepper = RecipeIngredient(name = "Pfefferkörner", quantity = 5.0, unit = MeasurementUnit.STUECK.name)
    private val banana = RecipeIngredient(name = "Banane", quantity = 1.0, unit = MeasurementUnit.STUECK.name)
    private val ingredients = listOf(flour, eggs, pepper, banana)

    @Test
    fun `plaintext token is replaced by scaled amount, unit and name`() {
        val result = substituteAmounts("Nimm {{Mehl}} dazu.", ingredients, base = 4, portions = 4, unitLabel = germanLabel)
        assertEquals("Nimm 500 Gramm Mehl dazu.", result)
    }

    @Test
    fun `token scales with portions`() {
        val result = substituteAmounts("Nimm {{Mehl}} dazu.", ingredients, base = 4, portions = 8, unitLabel = germanLabel)
        assertEquals("Nimm 1000 Gramm Mehl dazu.", result)
    }

    @Test
    fun `several tokens scale independently when the portions change`() {
        val apple = RecipeIngredient(name = "Apfel", quantity = 4.0, unit = MeasurementUnit.STUECK.name)
        val two = RecipeIngredient(name = "Banane", quantity = 2.0, unit = MeasurementUnit.STUECK.name)
        val result = substituteAmounts(
            "Schäle {{Banane}} und schneide {{Apfel}} klein.",
            listOf(two, apple),
            base = 2,
            portions = 3,
            unitLabel = germanLabel,
        )
        assertEquals("Schäle 3 Stück Banane und schneide 6 Stück Apfel klein.", result)
    }

    @Test
    fun `html-encoded braces from the rich editor are resolved`() {
        // So speichert der Rich-Text-Editor {{Mehl}} tatsächlich ab.
        val html = "<p>Nimm &lcub;&lcub;Mehl&rcub;&rcub; dazu.</p>"
        val result = substituteAmounts(html, ingredients, base = 4, portions = 4, unitLabel = germanLabel)
        assertEquals("<p>Nimm <b>500 Gramm Mehl</b> dazu.</p>", result)
    }

    @Test
    fun `umlaut ingredient name in encoded token matches and two tokens both resolve`() {
        // Reale Editor-Ausgabe: Umlaut im Namen ist als Entity kodiert.
        val html = "<p>&lcub;&lcub;Pfefferk&ouml;rner&rcub;&rcub; und &lcub;&lcub;Banane&rcub;&rcub;</p>"
        val result = substituteAmounts(html, ingredients, base = 1, portions = 1, unitLabel = germanLabel)
        assertEquals("<p><b>5 Stück Pfefferkörner</b> und <b>1 Stück Banane</b></p>", result)
    }

    @Test
    fun `case-insensitive match resolves to the ingredient's own spelling`() {
        val result = substituteAmounts("{{  mehl  }}", ingredients, base = 4, portions = 4, unitLabel = germanLabel)
        assertEquals("500 Gramm Mehl", result)
    }

    @Test
    fun `unknown ingredient falls back to the bare name`() {
        assertEquals(
            "Nimm Zimt dazu.",
            substituteAmounts("Nimm {{Zimt}} dazu.", ingredients, base = 4, portions = 4, unitLabel = germanLabel),
        )
    }

    @Test
    fun `text without tokens is returned unchanged`() {
        val text = "Alles verrühren."
        assertEquals(text, substituteAmounts(text, ingredients, base = 4, portions = 2, unitLabel = germanLabel))
    }
}
