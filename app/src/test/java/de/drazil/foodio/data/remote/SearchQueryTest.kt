package de.drazil.foodio.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests für die best-effort-Anreicherung der Such-Query ([SearchQuery]). Diät,
 * Zeit und Schwierigkeit werden als Stichwörter angehängt; die Bewertung gehört
 * nicht hierher (clientseitig in [PortalFilters]).
 */
class SearchQueryTest {

    @Test
    fun `plain query without filters is unchanged and trimmed`() {
        assertEquals("lasagne", SearchQuery.enrich("  lasagne  ", RecipeFilters()))
    }

    @Test
    fun `diet keyword is appended`() {
        assertEquals(
            "lasagne vegetarisch",
            SearchQuery.enrich("lasagne", RecipeFilters(diet = Diet.VEGETARIAN)),
        )
        assertEquals(
            "lasagne vegan",
            SearchQuery.enrich("lasagne", RecipeFilters(diet = Diet.VEGAN)),
        )
    }

    @Test
    fun `quick time stages add schnell but an hour does not`() {
        assertEquals("pasta schnell", SearchQuery.enrich("pasta", RecipeFilters(maxTime = MaxTime.MIN_15)))
        assertEquals("pasta schnell", SearchQuery.enrich("pasta", RecipeFilters(maxTime = MaxTime.MIN_30)))
        assertEquals("pasta", SearchQuery.enrich("pasta", RecipeFilters(maxTime = MaxTime.MIN_60)))
    }

    @Test
    fun `only easy difficulty adds a keyword`() {
        assertEquals("kuchen einfach", SearchQuery.enrich("kuchen", RecipeFilters(difficulty = Difficulty.EASY)))
        assertEquals("kuchen", SearchQuery.enrich("kuchen", RecipeFilters(difficulty = Difficulty.MEDIUM)))
        assertEquals("kuchen", SearchQuery.enrich("kuchen", RecipeFilters(difficulty = Difficulty.HARD)))
    }

    @Test
    fun `nutrition keyword is appended`() {
        assertEquals("salat kalorienarm", SearchQuery.enrich("salat", RecipeFilters(nutrition = Nutrition.LOW_CALORIE)))
        assertEquals("salat eiweißreich", SearchQuery.enrich("salat", RecipeFilters(nutrition = Nutrition.HIGH_PROTEIN)))
        assertEquals("salat low carb", SearchQuery.enrich("salat", RecipeFilters(nutrition = Nutrition.LOW_CARB)))
        assertEquals("salat", SearchQuery.enrich("salat", RecipeFilters(nutrition = Nutrition.ANY)))
    }

    @Test
    fun `keywords combine in order diet time difficulty nutrition`() {
        val q = SearchQuery.enrich(
            "lasagne",
            RecipeFilters(
                diet = Diet.VEGAN,
                maxTime = MaxTime.MIN_30,
                difficulty = Difficulty.EASY,
                nutrition = Nutrition.LOW_CALORIE,
            ),
        )
        assertEquals("lasagne vegan schnell einfach kalorienarm", q)
    }

    @Test
    fun `rating does not influence the query`() {
        assertEquals("salat", SearchQuery.enrich("salat", RecipeFilters(minRating = MinRating.FOUR_FIVE)))
    }

    @Test
    fun `empty query yields just the filter keyword`() {
        assertEquals("vegetarisch", SearchQuery.enrich("   ", RecipeFilters(diet = Diet.VEGETARIAN)))
    }
}
