package de.drazil.foodio.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

/** Aggregator-Filter: Quellenauswahl und Best-effort-Bewertungsfilter. */
class PortalFiltersTest {

    /** Minimale Test-Quelle (kein Netzwerk). */
    private class FakeSource(
        override val id: String,
        override val enabled: Boolean,
    ) : RecipeSource {
        override val experimental = false
        override val capabilities = SourceCapabilities()
        override suspend fun search(query: String, filters: RecipeFilters) = emptyList<PortalSearchItem>()
        override suspend fun loadDetail(id: String) = throw UnsupportedOperationException()
        override suspend fun downloadImage(url: String) = throw UnsupportedOperationException()
    }

    private fun item(id: String, rating: Double, votes: Int) =
        PortalSearchItem(sourceId = "s", id = id, title = id, imageUrl = null, rating = rating, votes = votes)

    @Test
    fun `selectTargets keeps only enabled and selected sources`() {
        val sources = listOf(
            FakeSource("chefkoch", enabled = true),
            FakeSource("bella", enabled = true),
            FakeSource("rezeptwelt", enabled = false),
        )
        // rezeptwelt ist deaktiviert und fällt raus, auch wenn ausgewählt.
        val targets = PortalFilters.selectTargets(sources, setOf("chefkoch", "rezeptwelt"))
        assertEquals(listOf("chefkoch"), targets.map { it.id })
    }

    @Test
    fun `rating filter keeps unknown ratings, drops known below threshold`() {
        val items = listOf(
            item("a", rating = 4.5, votes = 120),  // bleibt
            item("b", rating = 2.0, votes = 50),   // raus (< 4)
            item("c", rating = 0.0, votes = 0),    // bleibt (unbekannt)
        )
        val filtered = PortalFilters.byRating(items, MinRating.FOUR)
        assertEquals(listOf("a", "c"), filtered.map { it.id })
    }

    @Test
    fun `rating ANY returns everything`() {
        val items = listOf(item("a", 1.0, 5), item("b", 0.0, 0))
        assertEquals(items, PortalFilters.byRating(items, MinRating.ANY))
    }
}
