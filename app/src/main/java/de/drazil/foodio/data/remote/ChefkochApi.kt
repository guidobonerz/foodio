package de.drazil.foodio.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Dünner Client für die inoffizielle chefkoch.de-JSON-API. Kapselt OkHttp und
 * das JSON-Parsen; gibt DTOs ([ChefkochDtos]) zurück. Alle Aufrufe laufen auf
 * dem IO-Dispatcher und werfen bei Netz-/Parse-Fehlern eine [Exception], die
 * die Repository-/ViewModel-Schicht in einen Fehlerzustand übersetzt.
 *
 * Hinweis: Die Endpunkte sind undokumentiert. Ein gesetzter `User-Agent`
 * verringert das Risiko, dass die API Standard-Clients ablehnt. Schlägt das
 * Format um, muss nur diese Schicht + die DTOs angepasst werden.
 */
class ChefkochApi(
    private val client: OkHttpClient = defaultClient(),
    private val json: Json = Json { ignoreUnknownKeys = true },
) {

    /** Sucht Rezepte zu [query]. Leere Suche liefert eine leere Antwort. */
    suspend fun searchRecipes(query: String, offset: Int = 0, limit: Int = 20): ChefkochSearchResponse =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            if (q.isEmpty()) return@withContext ChefkochSearchResponse()
            val enc = URLEncoder.encode(q, Charsets.UTF_8.name())
            val url = "$BASE_URL/recipes?query=$enc&limit=$limit&offset=$offset"
            json.decodeFromString(ChefkochSearchResponse.serializer(), get(url))
        }

    /** Lädt das vollständige Rezept (inkl. Zutaten und Zubereitung). */
    suspend fun getRecipe(id: String): ChefkochRecipeDto =
        withContext(Dispatchers.IO) {
            json.decodeFromString(ChefkochRecipeDto.serializer(), get("$BASE_URL/recipes/$id"))
        }

    /** Lädt die Bilddatei unter [url] als Bytes (für den lokalen Import). */
    suspend fun downloadImage(url: String): ByteArray =
        withContext(Dispatchers.IO) {
            client.newCall(request(url)).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code} für $url")
                resp.body?.bytes() ?: error("Leere Antwort für $url")
            }
        }

    private fun get(url: String): String =
        client.newCall(request(url)).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} für $url")
            resp.body?.string() ?: error("Leere Antwort für $url")
        }

    private fun request(url: String): Request =
        Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()

    companion object {
        private const val BASE_URL = "https://api.chefkoch.de/v2"

        /** Mobiler User-Agent, damit die API wie für ihre eigene App antwortet. */
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 16) Foodio/0.1 (recipe import)"

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}
