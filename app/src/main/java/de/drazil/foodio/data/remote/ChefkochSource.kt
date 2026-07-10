package de.drazil.foodio.data.remote

/**
 * [RecipeSource] für chefkoch.de – kapselt die bestehende [ChefkochApi] und das
 * [ChefkochMapper]. Stabil (nicht experimentell). Bewertung wird clientseitig
 * im Aggregator gefiltert (der Rating-Wert liegt im Treffer); Diät best-effort
 * über Such-Query-Anreicherung.
 */
class ChefkochSource(
    private val api: ChefkochApi = ChefkochApi(),
) : RecipeSource {

    override val id: String = ID
    override val enabled: Boolean = true
    override val experimental: Boolean = false
    override val capabilities: SourceCapabilities =
        SourceCapabilities(serverRating = false, serverDiet = true)

    override suspend fun search(query: String, filters: RecipeFilters): List<PortalSearchItem> {
        val effectiveQuery = SearchQuery.enrich(query, filters)
        return api.searchRecipes(effectiveQuery).results.map { it.recipe }.map { dto ->
            PortalSearchItem(
                sourceId = id,
                id = dto.id,
                title = dto.title,
                imageUrl = ChefkochMapper.imageUrl(dto.previewImageUrlTemplate, THUMB_FORMAT),
                rating = dto.rating?.rating ?: 0.0,
                votes = dto.rating?.numVotes ?: 0,
            )
        }
    }

    override suspend fun loadDetail(id: String): RemoteRecipe {
        val dto = api.getRecipe(id)
        return RemoteRecipe(
            sourceId = this.id,
            id = dto.id,
            title = dto.title.trim(),
            servings = ChefkochMapper.toRecipe(dto).servings,
            steps = dto.instructions.trim(),
            imageUrl = ChefkochMapper.imageUrl(dto.previewImageUrlTemplate, IMPORT_FORMAT),
            ingredients = ChefkochMapper.toIngredients(dto),
            difficulty = ChefkochMapper.toDifficulty(dto),
            prepTime = ChefkochMapper.toPrepTime(dto),
            nutrition = ChefkochMapper.toNutrition(dto),
            sourceUrl = "https://www.chefkoch.de/rezepte/${dto.id}/",
        )
    }

    override suspend fun downloadImage(url: String): ByteArray = api.downloadImage(url)

    companion object {
        const val ID = "chefkoch"
        private const val THUMB_FORMAT = "crop-360x240"
        private const val IMPORT_FORMAT = "crop-960x640"
    }
}
