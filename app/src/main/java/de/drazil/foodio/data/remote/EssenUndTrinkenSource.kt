package de.drazil.foodio.data.remote

import java.net.URLEncoder

/**
 * [RecipeSource] für essen-und-trinken.de (RTL/G+J). **Experimentell.** Rezepte
 * unter `/rezepte/<slug>-<id>.html` liefern schema.org/Recipe-JSON-LD; das
 * Detail-Parsing übernimmt [JsonLdRecipeParser] (siehe [JsonLdRecipeSource]).
 *
 * Suche über `/suche?q=…`. Aus der Trefferliste werden die Detail-Links
 * (`…-<id>.html`) anhand des [detailPattern] gezogen.
 */
class EssenUndTrinkenSource : JsonLdRecipeSource() {

    override val id: String = ID
    override val base: String = BASE

    override fun searchUrl(query: String): String =
        "$BASE/suche?q=${URLEncoder.encode(query, Charsets.UTF_8.name())}"

    override val detailPattern: Regex =
        Regex("""^https://www\.essen-und-trinken\.de/rezepte/[^"]+-\d+\.html$""", RegexOption.IGNORE_CASE)

    companion object {
        const val ID = "essen_und_trinken"
        private const val BASE = "https://www.essen-und-trinken.de"
    }
}
