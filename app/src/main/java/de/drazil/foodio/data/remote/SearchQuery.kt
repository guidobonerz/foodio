package de.drazil.foodio.data.remote

/**
 * Baut aus Suchbegriff + [RecipeFilters] die **effektive Such-Query**, die an die
 * Portale geht. Zentrale Stelle für die best-effort-Anreicherung: Diät, Zeit und
 * Schwierigkeit lassen sich bei keinem Portal strukturiert (serverseitig) filtern,
 * daher werden sie als Stichwörter an die Volltextsuche angehängt (z. B.
 * „lasagne vegetarisch schnell"). Bewertung wird dagegen clientseitig auf der
 * Trefferliste gefiltert (siehe [PortalFilters]), nicht hier.
 *
 * Gemeinsam genutzt von allen Quellen ([ChefkochSource], [BellaCucinaSource],
 * [JsonLdRecipeSource]), damit die Anreicherung nur an einer Stelle lebt. Reiner
 * JVM-Code → unit-testbar.
 */
object SearchQuery {

    /** Suchbegriff plus die Stichwörter der gesetzten Filter, leerraumbereinigt. */
    fun enrich(query: String, filters: RecipeFilters): String =
        listOfNotNull(
            query.trim().ifEmpty { null },
            dietKeyword(filters.diet),
            timeKeyword(filters.maxTime),
            difficultyKeyword(filters.difficulty),
            nutritionKeyword(filters.nutrition),
        ).joinToString(" ")

    private fun dietKeyword(diet: Diet): String? = when (diet) {
        Diet.ANY -> null
        Diet.VEGETARIAN -> "vegetarisch"
        Diet.VEGAN -> "vegan"
    }

    // Nur die „schnell"-Stufen liefern ein sinnvolles Stichwort; eine Stunde ist
    // keine besondere Eigenschaft, die die Suche einschränken würde.
    private fun timeKeyword(maxTime: MaxTime): String? = when (maxTime) {
        MaxTime.MIN_15, MaxTime.MIN_30 -> "schnell"
        MaxTime.MIN_60, MaxTime.ANY -> null
    }

    private fun difficultyKeyword(difficulty: Difficulty): String? = when (difficulty) {
        Difficulty.EASY -> "einfach"
        Difficulty.ANY, Difficulty.MEDIUM, Difficulty.HARD -> null
    }

    // Die deutschen Rezeptportale taggen ihre Rezepte mit genau diesen Begriffen.
    private fun nutritionKeyword(nutrition: Nutrition): String? = when (nutrition) {
        Nutrition.ANY -> null
        Nutrition.LOW_CALORIE -> "kalorienarm"
        Nutrition.HIGH_PROTEIN -> "eiweißreich"
        Nutrition.LOW_CARB -> "low carb"
    }
}
