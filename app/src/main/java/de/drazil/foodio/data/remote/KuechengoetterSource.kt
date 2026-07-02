package de.drazil.foodio.data.remote

import java.net.URLEncoder

/**
 * [RecipeSource] für kuechengoetter.de (Gräfe und Unzer). **Experimentell.**
 * Rezepte liegen unter `/rezepte/<slug>-<id>` und liefern schema.org/Recipe-
 * JSON-LD, sodass das Detail-Parsing über [JsonLdRecipeParser] läuft
 * (siehe [JsonLdRecipeSource]).
 *
 * Die Suche `/suche?ich-mag=…` filtert – anders als bei einigen anderen JSON-LD-
 * Quellen – serverseitig echt nach dem Begriff und liefert die Rezept-Links im
 * HTML. Die numerische ID im [detailPattern] grenzt Rezepte von Kategorie-/
 * Übersichtsseiten unter `/rezepte/` (z. B. `/rezepte/rezepte-finden`) ab.
 */
class KuechengoetterSource : JsonLdRecipeSource() {

    override val id: String = ID
    override val base: String = BASE

    override fun searchUrl(query: String): String =
        "$BASE/suche?ich-mag=${URLEncoder.encode(query, Charsets.UTF_8.name())}"

    // /rezepte/<slug>-<id> – die numerische ID unterscheidet Rezepte von den
    // rein textuellen Kategorie-/Übersichtsseiten unter /rezepte/.
    override val detailPattern: Regex =
        Regex("""^https://www\.kuechengoetter\.de/rezepte/[a-z0-9-]+-\d+$""", RegexOption.IGNORE_CASE)

    companion object {
        const val ID = "kuechengoetter"
        private const val BASE = "https://www.kuechengoetter.de"
    }
}
