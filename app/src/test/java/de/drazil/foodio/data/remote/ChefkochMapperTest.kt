package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.MeasurementUnit
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Prüft das Mapping der chefkoch-API-DTOs auf die App-Domain – inklusive
 * Deserialisierung mit unbekannten Feldern (ignoreUnknownKeys) und der
 * Einheiten-Übersetzung. Reiner JVM-Test, kein Gerät nötig.
 */
class ChefkochMapperTest {

    private val json = Json { ignoreUnknownKeys = true }

    private val sampleDetail = """
        {
          "id": "12345",
          "title": "  Lasagne  ",
          "subtitle": "Klassiker",
          "instructions": "Schichten und backen.",
          "servings": 0,
          "unexpectedField": "wird ignoriert",
          "previewImageUrlTemplate": "https://img.chefkoch.de/rezepte/12345/bilder/<format>/lasagne.jpg",
          "nutrition": { "kCalories": 480, "fat": "22 g", "protein": 25 },
          "ingredientGroups": [
            {
              "header": null,
              "ingredients": [
                { "name": "Mehl", "unit": "g", "amount": 250.0 },
                { "name": "Olivenöl", "unit": "EL", "amount": 2.0 },
                { "name": "Salz", "unit": "", "amount": 0.0 },
                { "name": "Knoblauch", "unit": "Zehe", "amount": 2.0 }
              ]
            }
          ]
        }
    """.trimIndent()

    @Test
    fun `maps title steps and falls back to default servings`() {
        val dto = json.decodeFromString(ChefkochRecipeDto.serializer(), sampleDetail)
        val recipe = ChefkochMapper.toRecipe(dto)

        assertEquals("Lasagne", recipe.title)
        assertEquals("Schichten und backen.", recipe.steps)
        assertEquals(4, recipe.servings) // servings == 0 -> Default 4
    }

    @Test
    fun `maps nutrition object defensively and yields null without one`() {
        val dto = json.decodeFromString(ChefkochRecipeDto.serializer(), sampleDetail)
        assertEquals("Kalorien: 480 kcal · Fett: 22 g · Eiweiß: 25 g", ChefkochMapper.toNutrition(dto))

        // Fehlendes oder null-Feld (der Normalfall der API) -> keine Nährwerte.
        val bare = json.decodeFromString(ChefkochRecipeDto.serializer(), """{"id":"1","nutrition":null}""")
        assertNull(ChefkochMapper.toNutrition(bare))
    }

    @Test
    fun `maps units, keeps unknown unit in name, defaults empty amount`() {
        val dto = json.decodeFromString(ChefkochRecipeDto.serializer(), sampleDetail)
        val ingredients = ChefkochMapper.toIngredients(dto)

        assertEquals(4, ingredients.size)

        // g -> GRAMM, Menge erhalten
        assertEquals("Mehl", ingredients[0].name)
        assertEquals(MeasurementUnit.GRAMM.name, ingredients[0].unit)
        assertEquals(250.0, ingredients[0].quantity, 0.0)

        // EL -> ESSLOEFFEL
        assertEquals(MeasurementUnit.ESSLOEFFEL.name, ingredients[1].unit)

        // leere Einheit + Menge 0 -> STUECK, Menge 1.0
        assertEquals("Salz", ingredients[2].name)
        assertEquals(MeasurementUnit.STUECK.name, ingredients[2].unit)
        assertEquals(1.0, ingredients[2].quantity, 0.0)

        // unbekannte Einheit "Zehe" wandert in den Namen, Einheit STUECK
        assertEquals("Zehe Knoblauch", ingredients[3].name)
        assertEquals(MeasurementUnit.STUECK.name, ingredients[3].unit)
        assertEquals(2.0, ingredients[3].quantity, 0.0)
    }

    @Test
    fun `image url replaces format placeholder, null template stays null`() {
        val dto = json.decodeFromString(ChefkochRecipeDto.serializer(), sampleDetail)

        assertEquals(
            "https://img.chefkoch.de/rezepte/12345/bilder/crop-960x640/lasagne.jpg",
            ChefkochMapper.imageUrl(dto.previewImageUrlTemplate, "crop-960x640"),
        )
        assertNull(ChefkochMapper.imageUrl(null, "crop-960x640"))
    }
}
