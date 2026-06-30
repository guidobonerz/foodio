package de.drazil.foodio.data.remote

import java.net.URLEncoder
import java.util.Locale

/**
 * [RecipeSource] für kochbar.de (RTL/Burda). **Experimentell.** Rezepte unter
 * `/rezept/<id>/<Slug>.html` werden als schema.org/Recipe-JSON-LD ausgeliefert –
 * Detail-Parsing übernimmt daher [JsonLdRecipeParser] (siehe [JsonLdRecipeSource]).
 *
 * Suche: kochbar listet Treffer zu einem Begriff unter `/rezepte/<slug>.html`
 * (z. B. `/rezepte/lasagne-bolognese.html`). Aus dieser Liste werden die
 * Detail-Links (`/rezept/<id>/…`) extrahiert.
 */
class KochbarSource : JsonLdRecipeSource() {

    override val id: String = ID
    override val base: String = BASE

    override fun searchUrl(query: String): String {
        val slug = query.trim().lowercase(Locale.GERMAN).replace(Regex("\\s+"), "-")
        return "$BASE/rezepte/${URLEncoder.encode(slug, Charsets.UTF_8.name())}.html"
    }

    override val detailPattern: Regex =
        Regex("""^https://www\.kochbar\.de/rezept/\d+/[^"]+\.html$""", RegexOption.IGNORE_CASE)

    companion object {
        const val ID = "kochbar"
        private const val BASE = "https://www.kochbar.de"
    }
}
