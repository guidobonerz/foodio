package de.drazil.foodio.data.remote

/**
 * Abstraktion eines Rezept-Portals (chefkoch.de, bella-cucina.de, …). Die
 * einzige Stelle, die ein konkretes Portal kennt; der Aggregator
 * (CookingPortalRepository) arbeitet nur gegen dieses Interface.
 *
 * Implementierungen geben Treffer/Detail mit gesetztem [id]/`sourceId` zurück,
 * damit das Routing (Detail laden, Bild beim Import holen) eindeutig bleibt.
 */
interface RecipeSource {

    /** Stabile, technische Quellen-ID (z. B. "chefkoch"). */
    val id: String

    /** Im UI auswählbar? Deaktivierte Quellen (z. B. login-pflichtige) = false. */
    val enabled: Boolean

    /** Noch nicht verifizierte Quelle – im UI als "experimentell" kennzeichnen. */
    val experimental: Boolean

    /** Welche Filter die Quelle serverseitig beherrscht. */
    val capabilities: SourceCapabilities

    /** Sucht Rezepte. [filters] werden serverseitig angewandt, soweit möglich. */
    suspend fun search(query: String, filters: RecipeFilters): List<PortalSearchItem>

    /** Lädt das vollständige Rezept (Vorschau vor dem Import). */
    suspend fun loadDetail(id: String): RemoteRecipe

    /** Lädt die Bilddatei unter [url] als Bytes (für den lokalen Import). */
    suspend fun downloadImage(url: String): ByteArray
}
