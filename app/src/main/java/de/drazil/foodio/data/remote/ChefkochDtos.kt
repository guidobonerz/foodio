package de.drazil.foodio.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Serialisierbare DTOs für die (inoffizielle) chefkoch.de-JSON-API
 * `api.chefkoch.de/v2`. Bewusst nur die hier benötigten Felder; das Parsen
 * läuft mit `ignoreUnknownKeys = true` (siehe [ChefkochApi]), damit unbekannte
 * oder wechselnde Felder der undokumentierten API nicht zum Fehler führen.
 *
 * Diese Klassen sind die einzige Stelle, die das API-Format kennt – die übrige
 * App arbeitet mit den Domain-Entities (siehe [ChefkochMapper]).
 */

/** Antwort der Suche: `GET /v2/recipes?query=...`. */
@Serializable
data class ChefkochSearchResponse(
    val count: Int = 0,
    val results: List<ChefkochSearchResult> = emptyList()
)

/** Ein Treffer der Suche – das eigentliche Rezept steckt im `recipe`-Objekt. */
@Serializable
data class ChefkochSearchResult(
    val recipe: ChefkochRecipeDto = ChefkochRecipeDto()
)

/**
 * Rezept – sowohl in Suchtreffern (knapp) als auch im Detail
 * (`GET /v2/recipes/{id}`, mit [ingredientGroups]/[instructions]) verwendet.
 */
@Serializable
data class ChefkochRecipeDto(
    val id: String = "",
    val title: String = "",
    val subtitle: String? = null,
    val instructions: String = "",
    /** Portionsangabe der API; teils 0 oder fehlend. */
    val servings: Int? = null,
    @SerialName("ingredientGroups")
    val ingredientGroups: List<ChefkochIngredientGroup> = emptyList(),
    /** URL-Vorlage mit `<format>`-Platzhalter (z. B. crop-360x240). */
    @SerialName("previewImageUrlTemplate")
    val previewImageUrlTemplate: String? = null,
    @SerialName("imageCount")
    val imageCount: Int = 0,
    val rating: ChefkochRating? = null,
    /** Schwierigkeitsgrad 1–3 (Feldname unverifiziert; Default = unbekannt). */
    val difficulty: Int = 0,
    /** Zeiten in Minuten (Feldnamen unverifiziert; 0 = unbekannt). */
    val preparationTime: Int = 0,
    val totalTime: Int = 0,
    /**
     * Nährwerte (Feldname/Form unverifiziert, oft null). Als rohes JSON-Element
     * gehalten, damit jede Form der API toleriert wird – ausgewertet wird
     * defensiv in [ChefkochMapper.toNutrition] via [NutritionFormat].
     */
    val nutrition: JsonElement? = null
)

@Serializable
data class ChefkochRating(
    val rating: Double = 0.0,
    val numVotes: Int = 0
)

@Serializable
data class ChefkochIngredientGroup(
    val header: String? = null,
    val ingredients: List<ChefkochIngredientDto> = emptyList()
)

@Serializable
data class ChefkochIngredientDto(
    val name: String = "",
    /** Einheit als Freitext, z. B. "g", "EL", "Stück"; oft leer. */
    val unit: String = "",
    /** Menge; 0 bedeutet "ohne Mengenangabe" (z. B. Salz). */
    val amount: Double = 0.0
)
