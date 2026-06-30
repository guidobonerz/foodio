package de.drazil.foodio.data.remote

/**
 * Platzhalter für die Thermomix Rezeptwelt (rezeptwelt.de). **Deaktiviert**, da
 * der Zugriff einen Login erfordert (Folge-Stufe: Login-Screen + verschlüsselte
 * Zugangsdaten + Session-Cookie). Erscheint im UI nur als deaktivierte,
 * nicht wählbare Quelle; die Such-/Detail-Methoden werden daher nie aufgerufen.
 */
class RezeptweltSource : RecipeSource {

    override val id: String = ID
    override val enabled: Boolean = false
    override val experimental: Boolean = true
    override val capabilities: SourceCapabilities = SourceCapabilities()

    override suspend fun search(query: String, filters: RecipeFilters): List<PortalSearchItem> =
        throw UnsupportedOperationException("Rezeptwelt benötigt Login – noch nicht aktiv.")

    override suspend fun loadDetail(id: String): RemoteRecipe =
        throw UnsupportedOperationException("Rezeptwelt benötigt Login – noch nicht aktiv.")

    override suspend fun downloadImage(url: String): ByteArray =
        throw UnsupportedOperationException("Rezeptwelt benötigt Login – noch nicht aktiv.")

    companion object {
        const val ID = "rezeptwelt"
    }
}
