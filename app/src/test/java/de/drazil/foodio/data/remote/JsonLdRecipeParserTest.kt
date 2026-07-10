package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.MeasurementUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests für den gemeinsamen schema.org/Recipe-Parser ([JsonLdRecipeParser]),
 * der die neueren Quellen (kochbar.de, daskochrezept.de, essen-und-trinken.de,
 * marcelpaa.com) bedient. Deckt die gängigen JSON-LD-Varianten ab: `@graph`,
 * `@type` als Array, Schritte als HowToStep/HowToSection/String, sowie die
 * Titel-/Bild-Fallbacks.
 */
class JsonLdRecipeParserTest {

    // Realistisches JSON-LD im @graph mit HowToStep-Schritten und ISO-Zeit.
    private val graphPage = """
        <html><head>
        <title>Klassische Lasagne - Kochbar.de</title>
        <script type="application/ld+json">
        {
          "@context": "https://schema.org",
          "@graph": [
            { "@type": "WebPage", "name": "Seite" },
            {
              "@type": ["Recipe", "NewsArticle"],
              "name": "Klassische Lasagne",
              "image": ["https://img.example/lasagne-960.jpg"],
              "recipeYield": "4 Portionen",
              "totalTime": "PT1H30M",
              "recipeIngredient": ["500 g Mehl", "2 Eier", "1 Prise Salz"],
              "nutrition": {
                "@type": "NutritionInformation",
                "calories": "650 kcal",
                "fatContent": "32 g",
                "proteinContent": "38 g"
              },
              "recipeInstructions": [
                { "@type": "HowToStep", "text": "Den Teig <b>kneten</b>." },
                { "@type": "HowToStep", "text": "30 Minuten backen." }
              ]
            }
          ]
        }
        </script>
        </head><body></body></html>
    """.trimIndent()

    @Test
    fun `parses recipe nested in graph with type array`() {
        val r = JsonLdRecipeParser.parse(graphPage, "kochbar", "ID1")
        requireNotNull(r)
        assertEquals("kochbar", r.sourceId)
        assertEquals("ID1", r.id)
        assertEquals("Klassische Lasagne", r.title)
        assertEquals("https://img.example/lasagne-960.jpg", r.imageUrl)
        assertEquals(4, r.servings)
        assertEquals("1 Std. 30 Min.", r.prepTime)
    }

    @Test
    fun `nutrition information is formatted as a readable line`() {
        val r = JsonLdRecipeParser.parse(graphPage, "kochbar", "ID1")!!
        assertEquals("Kalorien: 650 kcal · Fett: 32 g · Eiweiß: 38 g", r.nutrition)
    }

    @Test
    fun `ingredients are mapped via the ingredient text parser`() {
        val r = JsonLdRecipeParser.parse(graphPage, "kochbar", "ID1")!!
        assertEquals(3, r.ingredients.size)
        assertEquals("Mehl", r.ingredients[0].name)
        assertEquals(MeasurementUnit.GRAMM.name, r.ingredients[0].unit)
        assertEquals(500.0, r.ingredients[0].quantity, 0.0)
        assertEquals("Eier", r.ingredients[1].name)
        assertEquals(2.0, r.ingredients[1].quantity, 0.0)
    }

    @Test
    fun `HowToStep html is stripped and steps are joined by line`() {
        val r = JsonLdRecipeParser.parse(graphPage, "kochbar", "ID1")!!
        assertEquals("Den Teig kneten.\n30 Minuten backen.", r.steps)
    }

    @Test
    fun `instructions as plain html string are flattened`() {
        val page = """
            <script type="application/ld+json">
            {"@type":"Recipe","name":"Suppe",
             "recipeIngredient":["1 l Wasser"],
             "recipeInstructions":"<p>Wasser kochen.</p><p>Würzen.</p>"}
            </script>
        """.trimIndent()
        val r = JsonLdRecipeParser.parse(page, "x", "id")!!
        assertEquals("Suppe", r.title)
        assertEquals("Wasser kochen.\nWürzen.", r.steps)
    }

    @Test
    fun `named HowToSections become stages (steps only)`() {
        val page = """
            <script type="application/ld+json">
            {"@type":"Recipe","name":"Menü","recipeIngredient":["2 Eier"],
             "recipeInstructions":[
               {"@type":"HowToSection","name":"Teig","itemListElement":[
                  {"@type":"HowToStep","text":"Mehl mischen."}
               ]},
               {"@type":"HowToSection","name":"Backen","itemListElement":[
                  {"@type":"HowToStep","text":"Backen."}
               ]}
             ]}
            </script>
        """.trimIndent()
        val r = JsonLdRecipeParser.parse(page, "x", "id")!!
        // Zwei benannte Abschnitte ⇒ zwei Schritt-Etappen; die Zutat bleibt auf Rezept-Ebene.
        assertEquals(listOf("Teig", "Backen"), r.stages.map { it.title })
        assertEquals("Mehl mischen.", r.stages[0].steps)
        assertEquals("Backen.", r.stages[1].steps)
        assertEquals(1, r.ingredients.size)
    }

    @Test
    fun `ingredient group headers group ingredients into stages and attach matching section steps`() {
        val page = """
            <script type="application/ld+json">
            {"@type":"Recipe","name":"Brot",
             "recipeIngredient":[
               "Für den Sauerteig:","100 g Mehl","100 ml Wasser",
               "Für den Hauptteig:","500 g Mehl","10 g Salz"
             ],
             "recipeInstructions":[
               {"@type":"HowToSection","name":"Sauerteig","itemListElement":[
                  {"@type":"HowToStep","text":"Mehl und Wasser mischen, reifen lassen."}
               ]},
               {"@type":"HowToSection","name":"Hauptteig","itemListElement":[
                  {"@type":"HowToStep","text":"Alles verkneten und backen."}
               ]}
             ]}
            </script>
        """.trimIndent()
        val r = JsonLdRecipeParser.parse(page, "x", "id")!!
        assertEquals(0, r.ingredients.size) // alles in Etappen gruppiert
        assertEquals(listOf("Für den Sauerteig", "Für den Hauptteig"), r.stages.map { it.title })
        assertEquals(2, r.stages[0].ingredients.size)
        assertEquals("Mehl", r.stages[0].ingredients[0].name)
        assertTrue(r.stages[0].steps.contains("reifen lassen"))
        assertTrue(r.stages[1].steps.contains("verkneten"))
    }

    @Test
    fun `falls back to title tag and og image when recipe omits them`() {
        val page = """
            <html><head>
            <title>Apfelkuchen | Essen und Trinken</title>
            <meta property="og:image" content="https://img.example/apfel.jpg">
            <script type="application/ld+json">
            {"@type":"Recipe","recipeIngredient":["3 Äpfel"],"recipeInstructions":"Backen."}
            </script>
            </head></html>
        """.trimIndent()
        val r = JsonLdRecipeParser.parse(page, "x", "id")!!
        assertEquals("Apfelkuchen", r.title)
        assertEquals("https://img.example/apfel.jpg", r.imageUrl)
        // Kein recipeYield → Standardportionen.
        assertEquals(4, r.servings)
    }

    @Test
    fun `image given as ImageObject is read from its url`() {
        val page = """
            <script type="application/ld+json">
            {"@type":"Recipe","name":"X","recipeIngredient":["1 Ei"],
             "recipeInstructions":"Y",
             "image":{"@type":"ImageObject","url":"https://img.example/x.jpg"}}
            </script>
        """.trimIndent()
        assertEquals("https://img.example/x.jpg", JsonLdRecipeParser.parse(page, "s", "i")!!.imageUrl)
    }

    @Test
    fun `returns null when no recipe json-ld present`() {
        val page = """
            <html><head>
            <script type="application/ld+json">{"@type":"WebSite","name":"Foo"}</script>
            </head></html>
        """.trimIndent()
        assertNull(JsonLdRecipeParser.parse(page, "x", "id"))
        assertNull(JsonLdRecipeParser.parse("<html></html>", "x", "id"))
    }

    @Test
    fun `prep time falls back to prepTime when totalTime missing`() {
        val page = """
            <script type="application/ld+json">
            {"@type":"Recipe","name":"X","recipeIngredient":["1 Ei"],
             "recipeInstructions":"Y","prepTime":"PT20M"}
            </script>
        """.trimIndent()
        assertEquals("20 Min.", JsonLdRecipeParser.parse(page, "s", "i")!!.prepTime)
    }

    @Test
    fun `blank ingredient lines are dropped`() {
        val page = """
            <script type="application/ld+json">
            {"@type":"Recipe","name":"X","recipeIngredient":["500 g Mehl","   ",""],
             "recipeInstructions":"Y"}
            </script>
        """.trimIndent()
        val r = JsonLdRecipeParser.parse(page, "s", "i")!!
        assertEquals(1, r.ingredients.size)
        assertTrue(r.ingredients.all { it.name.isNotBlank() })
    }
}
