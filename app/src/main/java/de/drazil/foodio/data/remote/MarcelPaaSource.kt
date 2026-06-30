package de.drazil.foodio.data.remote

import java.net.URLEncoder

/**
 * [RecipeSource] für marcelpaa.com (WordPress, Schwerpunkt Backen).
 * **Experimentell.** Rezepte unter `/rezepte/<slug>/` liefern als WordPress-Seite
 * schema.org/Recipe-JSON-LD; das Detail-Parsing übernimmt [JsonLdRecipeParser]
 * (siehe [JsonLdRecipeSource]).
 *
 * Suche über die WordPress-Volltextsuche `/?s=…`. Das [detailPattern] grenzt
 * Rezeptseiten von den Kategorie-Archiven (`/rezepte/rezept-kategorien/…`) ab.
 */
class MarcelPaaSource : JsonLdRecipeSource() {

    override val id: String = ID
    override val base: String = BASE

    override fun searchUrl(query: String): String =
        "$BASE/?s=${URLEncoder.encode(query, Charsets.UTF_8.name())}"

    // /rezepte/<slug>/ – aber nicht das Kategorie-Archiv /rezepte/rezept-kategorien/…
    override val detailPattern: Regex =
        Regex("""^https://www\.marcelpaa\.com/rezepte/(?!rezept-kategorien/)[^"/]+/?$""", RegexOption.IGNORE_CASE)

    companion object {
        const val ID = "marcelpaa"
        private const val BASE = "https://www.marcelpaa.com"
    }
}
