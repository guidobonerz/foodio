package de.drazil.foodio.data.remote

/**
 * Reine, testbare Filter-/Auswahllogik des Kochportal-Aggregators. Bewusst ohne
 * Android-/Netzwerkabhängigkeiten, damit das Verhalten per Unit-Test
 * abgesichert ist (siehe CookingPortalRepository).
 */
object PortalFilters {

    /** Aktivierte und ausgewählte Quellen – nur diese werden abgefragt. */
    fun selectTargets(sources: List<RecipeSource>, sourceIds: Set<String>): List<RecipeSource> =
        sources.filter { it.enabled && it.id in sourceIds }

    /**
     * Best-effort-Bewertungsfilter: entfernt Treffer mit **bekanntem** Rating
     * unter der Schwelle. Treffer ohne Bewertung (votes == 0) bleiben erhalten,
     * weil sie nicht zuverlässig beurteilt werden können.
     */
    fun byRating(items: List<PortalSearchItem>, minRating: MinRating): List<PortalSearchItem> {
        val min = minRating.threshold
        if (min <= 0.0) return items
        return items.filter { it.votes == 0 || it.rating >= min }
    }
}
