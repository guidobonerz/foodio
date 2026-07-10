package de.drazil.foodio.ui.portal

import de.drazil.foodio.data.remote.Difficulty
import de.drazil.foodio.data.remote.Diet
import de.drazil.foodio.data.remote.MaxTime
import de.drazil.foodio.data.remote.MinRating
import de.drazil.foodio.data.remote.Nutrition
import de.drazil.foodio.data.remote.PortalSearchItem
import de.drazil.foodio.data.remote.RemoteRecipe
import de.drazil.foodio.data.remote.SourceInfo

/**
 * Zustand der Kochportal-Suche inkl. Quellenauswahl und Filter. [searched]
 * markiert, ob bereits gesucht wurde (steuert Start- vs. Leerzustand);
 * [failedSources] enthält Quellen, die beim letzten Lauf nicht erreichbar waren.
 */
data class PortalUiState(
    val query: String = "",
    val sources: List<SourceInfo> = emptyList(),
    val selectedSources: Set<String> = emptySet(),
    val diet: Diet = Diet.ANY,
    val minRating: MinRating = MinRating.ANY,
    val maxTime: MaxTime = MaxTime.ANY,
    val difficulty: Difficulty = Difficulty.ANY,
    val nutrition: Nutrition = Nutrition.ANY,
    val results: List<PortalSearchItem> = emptyList(),
    val loading: Boolean = false,
    val searched: Boolean = false,
    val error: String? = null,
    val failedSources: List<String> = emptyList(),
) {
    /** Standard-Quellenauswahl (alle aktivierten Quellen). */
    private val defaultSources: Set<String>
        get() = sources.filter { it.enabled }.map { it.id }.toSet()

    /** True, sobald irgendein Filter vom Standard abweicht (für die Icon-Markierung). */
    val filtersActive: Boolean
        get() = diet != Diet.ANY ||
            minRating != MinRating.ANY ||
            maxTime != MaxTime.ANY ||
            difficulty != Difficulty.ANY ||
            nutrition != Nutrition.ANY ||
            selectedSources != defaultSources
}

/** Zustand der Rezept-Vorschau (Detail) vor dem Import. */
data class PortalDetailState(
    val recipe: RemoteRecipe? = null,
    val loading: Boolean = true,
    val importing: Boolean = false,
    val error: String? = null,
)
