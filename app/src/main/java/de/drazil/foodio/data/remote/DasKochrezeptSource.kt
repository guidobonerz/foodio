package de.drazil.foodio.data.remote

import java.net.URLEncoder

/**
 * [RecipeSource] für daskochrezept.de (Burda). **Experimentell.** Rezepte unter
 * `/rezepte/<slug>` werden als schema.org/Recipe-JSON-LD ausgeliefert, sodass
 * das Detail-Parsing über [JsonLdRecipeParser] läuft (siehe [JsonLdRecipeSource]).
 *
 * Hinweis: Die Suche (`/suche?searchterm=…`) konnte nicht live verifiziert werden
 * (die Seite blockt automatisierte Crawler). Das stabile *Detail*-Muster filtert
 * die Trefferliste; passt das Such-Markup nicht, liefert die Suche leer und nur
 * diese Klasse muss angepasst werden.
 */
class DasKochrezeptSource : JsonLdRecipeSource() {

    override val id: String = ID
    override val base: String = BASE

    override fun searchUrl(query: String): String =
        "$BASE/suche?searchterm=${URLEncoder.encode(query, Charsets.UTF_8.name())}"

    override val detailPattern: Regex =
        Regex("""^https://www\.daskochrezept\.de/rezepte/[^"/]+/?$""", RegexOption.IGNORE_CASE)

    companion object {
        const val ID = "daskochrezept"
        private const val BASE = "https://www.daskochrezept.de"
    }
}
