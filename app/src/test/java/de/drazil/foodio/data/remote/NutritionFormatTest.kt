package de.drazil.foodio.data.remote

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Prüft die tolerante Nährwert-Aufbereitung ([NutritionFormat]) für beide
 * Lieferanten: schema.org-`NutritionInformation` (JSON-LD-Quellen) und das
 * chefkoch-artige `nutrition`-Objekt (abweichende Schlüssel, Zahlen statt
 * Strings). Reiner JVM-Test.
 */
class NutritionFormatTest {

    private fun parse(raw: String) = Json.parseToJsonElement(raw)

    @Test
    fun `schema org values with units pass through in canonical order`() {
        val el = parse(
            """{"@type":"NutritionInformation","proteinContent":"12 g",
                "calories":"250 kcal","fatContent":"10 g","carbohydrateContent":"30 g"}""",
        )
        assertEquals(
            "Kalorien: 250 kcal · Fett: 10 g · Kohlenhydrate: 30 g · Eiweiß: 12 g",
            NutritionFormat.fromJson(el),
        )
    }

    @Test
    fun `bare numbers get their unit and the word calories becomes kcal`() {
        val el = parse("""{"calories":"434 calories","proteinContent":"12","fatContent":10.5}""")
        assertEquals(
            "Kalorien: 434 kcal · Fett: 10.5 g · Eiweiß: 12 g",
            NutritionFormat.fromJson(el),
        )
    }

    @Test
    fun `chefkoch style keys and numeric values are mapped`() {
        val el = parse("""{"kCalories":300,"fat":"9 g","carbohydrates":"30 g","protein":21}""")
        assertEquals(
            "Kalorien: 300 kcal · Fett: 9 g · Kohlenhydrate: 30 g · Eiweiß: 21 g",
            NutritionFormat.fromJson(el),
        )
    }

    @Test
    fun `object wrapped in an array is unwrapped`() {
        val el = parse("""[{"calories":"100 kcal"}]""")
        assertEquals("Kalorien: 100 kcal", NutritionFormat.fromJson(el))
    }

    @Test
    fun `null missing or unusable input yields null`() {
        assertNull(NutritionFormat.fromJson(null))
        assertNull(NutritionFormat.fromJson(parse("null")))
        assertNull(NutritionFormat.fromJson(parse(""""250 kcal"""")))
        assertNull(NutritionFormat.fromJson(parse("{}")))
        assertNull(NutritionFormat.fromJson(parse("""{"servingSize":"1 Portion","calories":""}""")))
    }
}
