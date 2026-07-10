package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.RecipeIngredient

/**
 * Ein Suchtreffer eines Portals, aufbereitet für die Liste. [sourceId]
 * verweist auf die [RecipeSource], aus der der Treffer stammt – nötig, um das
 * Detail später aus derselben Quelle zu laden.
 */
data class PortalSearchItem(
    val sourceId: String,
    val id: String,
    val title: String,
    val imageUrl: String?,
    val rating: Double,
    val votes: Int,
)

/**
 * Ein vom Portal geladenes Rezept – Vorschau vor dem Import. Enthält bereits die
 * auf die App-Domain gemappten Zutaten. [sourceId] erlaubt es, das Bild beim
 * Import über die richtige Quelle herunterzuladen.
 */
data class RemoteRecipe(
    val sourceId: String,
    val id: String,
    val title: String,
    val servings: Int,
    val steps: String,
    val imageUrl: String?,
    val ingredients: List<RecipeIngredient>,
    /** Optionale Zusatzangaben des Portals (z. B. „leicht", „30 Min."). */
    val difficulty: String? = null,
    val prepTime: String? = null,
    /** Nährwerte als lesbare Zeile (siehe [NutritionFormat]), falls das Portal welche liefert. */
    val nutrition: String? = null,
    /** Original-Link des Rezepts auf dem Portal (für die Übernahme ins lokale Rezept). */
    val sourceUrl: String? = null,
    /**
     * Aus dem Portal abgeleitete Etappen (z. B. „Für den Teig", „Für die Füllung")
     * mit gruppierten Zutaten und – falls erkennbar – eigenen Schritten. Leer,
     * wenn das Rezept keine Gliederung erkennen lässt. [ingredients] enthält dann
     * nur die Zutaten **ohne** Etappen-Zuordnung.
     */
    val stages: List<RemoteStage> = emptyList(),
)

/** Eine aus einem Portal-Rezept abgeleitete Etappe (Vorschau vor dem Import). */
data class RemoteStage(
    val title: String,
    val steps: String = "",
    val ingredients: List<RecipeIngredient> = emptyList(),
)

/** Anzeige-Info einer Quelle für die Quellenauswahl im UI. */
data class SourceInfo(
    val id: String,
    val enabled: Boolean,
    val experimental: Boolean,
)

/**
 * Ergebnis einer (ggf. portalübergreifenden) Suche: zusammengeführte Treffer
 * plus die IDs der Quellen, die nicht erreichbar waren (für einen dezenten
 * Hinweis im UI – Teilergebnisse statt Totalausfall).
 */
data class SearchOutcome(
    val items: List<PortalSearchItem> = emptyList(),
    val failedSources: List<String> = emptyList(),
)
