package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.MeasurementUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests gegen die reale Struktur von bella-cucina.de (Klartext nach
 * [HtmlText.stripHtml] bzw. das Such-Markup), abgeleitet aus
 * `/spaghetti-bolognese.php` und `/?s=bolognese`.
 */
class BellaCucinaParserTest {

    // Klartext, wie ihn stripHtml aus der Rezeptseite liefert (gekürzt) – inkl.
    // Meta-Zeilen und einer wiederholten Zutaten-Karte am Ende.
    private val detailText = """
        Spaghetti Bolognese Rezept
        Zutaten:
        500 g Rinderhack
        50 g Speck
        1 Zwiebel
        3 Knoblauchzehen
        2 El Tomatenmark
        150 ml Rotwein
        2 TL Oregano
        Eine Prise Salz
        500 g Spaghetti
        80g frischer Parmesan (Stück)
        Portionen: 4
        Schwierigkeit: leicht
        Zubereitungszeit: 30 Minuten
        Zubereitung von Spaghetti Bolognese
        Für die Spaghetti Bolognese die Zwiebeln und Knoblauch hacken.
        Den Sellerie, die Karotte und den Speck in kleine Würfel schneiden.
        Zutaten
        500 g Rinderhack
        50 g Speck
        Diese Rezepte könnten dir auch gefallen
        Lasagne Bolognese
    """.trimIndent()

    @Test
    fun `ingredients are extracted and stop before Portionen`() {
        val ingredients = BellaCucinaParser.parseIngredients(detailText)
        assertEquals(10, ingredients.size)

        assertEquals("Rinderhack", ingredients[0].name)
        assertEquals(MeasurementUnit.GRAMM.name, ingredients[0].unit)
        assertEquals(500.0, ingredients[0].quantity, 0.0)

        assertEquals(MeasurementUnit.ESSLOEFFEL.name, ingredients[4].unit) // 2 El Tomatenmark
        assertEquals(MeasurementUnit.MILLILITER.name, ingredients[5].unit) // 150 ml Rotwein

        // "80g frischer Parmesan (Stück)" – Zahl an Einheit geklebt.
        val parmesan = ingredients.last()
        assertEquals("frischer Parmesan (Stück)", parmesan.name)
        assertEquals(MeasurementUnit.GRAMM.name, parmesan.unit)
        assertEquals(80.0, parmesan.quantity, 0.0)

        // Nichts aus dem Zubereitungs-/Portionen-Block ist hereingerutscht.
        assertTrue(ingredients.none { it.name.contains("Portionen") || it.name.contains("Zwiebeln und") })
    }

    @Test
    fun `blank lines between ingredients do not cut the list short`() {
        // stripHtml kann zwischen Einträgen Leerzeilen erzeugen – es muss
        // trotzdem die vollständige Liste übernommen werden (nicht nur die erste).
        val text = """
            Zutaten:
            500 g Rinderhack

            50 g Speck

            1 Zwiebel
            Portionen: 4
        """.trimIndent()
        val ingredients = BellaCucinaParser.parseIngredients(text)
        assertEquals(3, ingredients.size)
        assertEquals(listOf("Rinderhack", "Speck", "Zwiebel"), ingredients.map { it.name })
    }

    @Test
    fun `ingredients stop at related-recipes section`() {
        val text = """
            Zutaten:
            500 g Rinderhack
            1 Zwiebel
            Das könnte Sie auch interessieren
            Lasagne Bolognese Rezept
            Ragu Bianco Rezept
        """.trimIndent()
        val ingredients = BellaCucinaParser.parseIngredients(text)
        assertEquals(listOf("Rinderhack", "Zwiebel"), ingredients.map { it.name })
    }

    @Test
    fun `prose sentence ends the ingredient list even without a heading`() {
        val text = """
            Zutaten:
            500 g Rinderhack
            1 Zwiebel
            Vermische das Rinderhack gründlich mit der gehackten Zwiebel und brate alles an.
            Das könnte Sie auch interessieren
        """.trimIndent()
        val ingredients = BellaCucinaParser.parseIngredients(text)
        assertEquals(listOf("Rinderhack", "Zwiebel"), ingredients.map { it.name })
    }

    @Test
    fun `steps recognise an Anleitung heading and stop at footer`() {
        val text = """
            Zutaten:
            1 Zwiebel
            Anleitung
            Die Zwiebel schälen und hacken.
            Tags: pasta
        """.trimIndent()
        assertEquals(1, BellaCucinaParser.parseIngredients(text).size)
        assertEquals("Die Zwiebel schälen und hacken.", BellaCucinaParser.parseSteps(text))
    }

    @Test
    fun `servings parsed from Portionen line`() {
        assertEquals(4, BellaCucinaParser.parseServings(detailText))
    }

    @Test
    fun `steps start after Zubereitung and exclude the trailing ingredient recap`() {
        val steps = BellaCucinaParser.parseSteps(detailText)
        assertTrue(steps.startsWith("Für die Spaghetti Bolognese"))
        assertTrue(steps.contains("Würfel schneiden"))
        // Die „Zubereitungszeit"-Meta-Zeile darf nicht als Überschrift gelten.
        assertTrue(!steps.contains("Minuten"))
        // Die wiederholte Zutaten-Karte am Ende gehört nicht in den Rezepttext.
        assertTrue(!steps.contains("Zutaten"))
        assertTrue(!steps.contains("Rinderhack"))
        assertTrue(!steps.contains("Diese Rezepte"))
    }

    @Test
    fun `difficulty and prep time are read from meta lines`() {
        assertEquals("leicht", BellaCucinaParser.parseDifficulty(detailText))
        assertEquals("30 Minuten", BellaCucinaParser.parsePrepTime(detailText))
    }

    @Test
    fun `nutrition is read from Naehrwerte or Kalorien lines`() {
        // Seite ohne Nährwert-Zeile (wie das Standard-Beispiel) -> null.
        assertNull(BellaCucinaParser.parseNutrition(detailText))

        val withNutrition = "Rezept\nNährwerte pro Portion: 650 kcal, 22 g Fett\nZubereitung"
        assertEquals("650 kcal, 22 g Fett", BellaCucinaParser.parseNutrition(withNutrition))

        // Reine Kalorienzeile bekommt ihr Label vorangestellt.
        val caloriesOnly = "Rezept\nKalorien: 480 kcal\nZubereitung"
        assertEquals("Kalorien: 480 kcal", BellaCucinaParser.parseNutrition(caloriesOnly))
    }

    @Test
    fun `search results filter to recipes and capture thumbnail`() {
        val html = """
            <div>
              <a href="https://www.bella-cucina.de/spaghetti-bolognese.php" title="Spaghetti Bolognese Rezept">
                <img src="https://www.bella-cucina.de/wp-content/uploads/2016/11/bolognese-263x138.jpg" alt="x" class="">
              </a>
              <a href="https://www.bella-cucina.de/spaghetti-bolognese.php" title="Spaghetti Bolognese Rezept">Spaghetti Bolognese</a>
            </div>
            <div>
              <a href="https://www.bella-cucina.de/warum-die-italienische-kueche-besonders-gesund-ist.php" title="Warum die italienische Küche besonders gesund ist">
                <img src="https://www.bella-cucina.de/wp-content/uploads/2023/06/pasta-263x138.jpg" alt="x" class="">
              </a>
            </div>
            <a href="https://www.bella-cucina.de/italienische-rezepte/pasta-rezepte" title="Pasta Rezepte">Pasta</a>
        """.trimIndent()

        val hits = BellaCucinaParser.parseSearchResults(html)
        // Nur das Rezept (Titel enthält "Rezept"); Artikel und Kategorie-Link raus.
        assertEquals(1, hits.size)
        assertEquals("https://www.bella-cucina.de/spaghetti-bolognese.php", hits[0].url)
        assertEquals("Spaghetti Bolognese Rezept", hits[0].title)
        assertEquals("https://www.bella-cucina.de/wp-content/uploads/2016/11/bolognese-263x138.jpg", hits[0].thumb)
    }

    @Test
    fun `page title strips site suffix, og image read`() {
        val html = """
            <html><head>
            <title>Spaghetti Bolognese Rezept - Bella-Cucina</title>
            <meta property="og:image" content="https://www.bella-cucina.de/wp-content/uploads/2016/11/bolognese.jpg">
            </head></html>
        """.trimIndent()
        assertEquals("Spaghetti Bolognese Rezept", BellaCucinaParser.pageTitle(html))
        assertEquals(
            "https://www.bella-cucina.de/wp-content/uploads/2016/11/bolognese.jpg",
            BellaCucinaParser.ogImage(html),
        )
        assertNull(BellaCucinaParser.ogImage("<html></html>"))
    }
}
