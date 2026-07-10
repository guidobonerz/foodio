package de.drazil.foodio.data.backup

import kotlinx.serialization.Serializable

/**
 * Serialisierbares JSON-Format für Export/Import des Rezept-Moduls. Bewusst von
 * den ObjectBox-Entities getrennt (siehe docs/backup-import.md), damit das
 * Dateiformat stabil bleibt, auch wenn sich das DB-Modell ändert. [schemaVersion]
 * erlaubt künftige Migrationen. Bilder sind **nicht** enthalten (gerätelokal).
 */
@Serializable
data class RecipeBackup(
    val schemaVersion: Int = 1,
    val exportedAt: Long = 0,
    val recipes: List<RecipeDto> = emptyList(),
)

@Serializable
data class RecipeDto(
    val title: String = "",
    val steps: String = "",
    val servings: Int = 4,
    val difficulty: String? = null,
    val prepTime: String? = null,
    /** Nährwerte als Freitext; null/fehlend in älteren Backups. */
    val nutrition: String? = null,
    /** Original-Link, falls aus einem Portal übernommen. */
    val sourceUrl: String? = null,
    /** Lokale Bewertung (1–5, 0 = unbewertet); fehlt in älteren Backups. */
    val rating: Int = 0,
    /** Zutaten auf Rezept-Ebene (ohne Etappe). */
    val ingredients: List<IngredientDto> = emptyList(),
    /** Etappen samt eigener Zutaten; leer/fehlend bei Rezepten ohne Etappen. */
    val stages: List<StageDto> = emptyList(),
)

@Serializable
data class StageDto(
    val title: String = "",
    val steps: String = "",
    val duration: String? = null,
    val ingredients: List<IngredientDto> = emptyList(),
)

@Serializable
data class IngredientDto(
    val name: String = "",
    val quantity: Double = 1.0,
    val unit: String = "STUECK",
    /** Kommagetrennte Alternativen; null/fehlend bei Zutaten ohne Alternativen. */
    val alternatives: String? = null,
    /** Zustände (kommagetrennte enum.names von IngredientCondition); null/fehlend = keiner. */
    val conditions: String? = null,
    /** Inhalt eines Gebindes (z. B. 0,75 Liter je Flasche); null/fehlend = nicht angegeben. */
    val contentQuantity: Double? = null,
    val contentUnit: String? = null,
)

/** Ergebnis eines Imports: neu angelegte und als Duplikat übersprungene Rezepte. */
data class ImportResult(
    val imported: Int,
    val skipped: Int,
)
