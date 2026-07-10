package de.drazil.foodio.data.remote

/** Ernährungsfilter für die Portal-Suche (Einfachauswahl). */
enum class Diet { ANY, VEGETARIAN, VEGAN }

/** Mindestbewertung als Stufen; [threshold] in Sternen (0 = egal). */
enum class MinRating(val threshold: Double) {
    ANY(0.0),
    THREE(3.0),
    FOUR(4.0),
    FOUR_FIVE(4.5),
}

/**
 * Maximale Zubereitungszeit als Stufen. Best-effort: die Trefferliste der
 * Portale enthält keine strukturierte Zeit, daher wirkt der Filter nur als
 * Stichwort in der Such-Query (siehe [SearchQuery]).
 */
enum class MaxTime { ANY, MIN_15, MIN_30, MIN_60 }

/**
 * Schwierigkeitsgrad. Ebenfalls best-effort über ein Such-Stichwort, da die
 * Trefferliste keinen strukturierten Schwierigkeitsgrad liefert (siehe
 * [SearchQuery]).
 */
enum class Difficulty { ANY, EASY, MEDIUM, HARD }

/**
 * Nährwert-Ausrichtung. Wie Zeit/Schwierigkeit best-effort über ein
 * Such-Stichwort ([SearchQuery]) – die Trefferliste der Portale enthält keine
 * strukturierten Nährwerte, auf die sich clientseitig filtern ließe.
 */
enum class Nutrition { ANY, LOW_CALORIE, HIGH_PROTEIN, LOW_CARB }

/** Aktive Filter einer Suche. */
data class RecipeFilters(
    val diet: Diet = Diet.ANY,
    val minRating: MinRating = MinRating.ANY,
    val maxTime: MaxTime = MaxTime.ANY,
    val difficulty: Difficulty = Difficulty.ANY,
    val nutrition: Nutrition = Nutrition.ANY,
)

/**
 * Welche Filter eine Quelle **serverseitig** zuverlässig kann. Was nicht
 * serverseitig geht, versucht der Aggregator best-effort clientseitig
 * (siehe CookingPortalRepository).
 */
data class SourceCapabilities(
    val serverRating: Boolean = false,
    val serverDiet: Boolean = false,
)
