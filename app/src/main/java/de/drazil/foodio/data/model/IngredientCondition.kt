package de.drazil.foodio.data.model

import androidx.annotation.StringRes
import de.drazil.foodio.R

/**
 * Zustand einer Zutat / eines Artikels (z. B. „warm", „sauer", „dry"). Wird –
 * wie [MeasurementUnit] – als enum.name gespeichert. Da **mehrere** Zustände
 * möglich sind, liegen sie kommagetrennt in einem String; kein Eintrag bedeutet
 * „kein Zustand". Gemeinsam genutzt von [RecipeIngredient], [PantryItem] und
 * [ShoppingItem]. Der Anzeigename kommt als String-Ressource ([labelRes]),
 * damit er der App-Sprache folgt.
 */
enum class IngredientCondition(@param:StringRes val labelRes: Int) {
    RED(R.string.condition_red),
    GREEN(R.string.condition_green),
    YELLOW(R.string.condition_yellow),
    SPICY(R.string.condition_spicy),
    BITTER(R.string.condition_bitter),
    SWEET(R.string.condition_sweet),
    SOUR(R.string.condition_sour),
    DRY(R.string.condition_dry),
    WARM(R.string.condition_warm),
    COLD(R.string.condition_cold),
    WHISKED(R.string.condition_whisked),
    GROUND(R.string.condition_ground),
    WHOLE(R.string.condition_whole),
    CHOPPED(R.string.condition_chopped),
    PUREED(R.string.condition_pureed),
    HALVED(R.string.condition_halved),
    CHUNKY(R.string.condition_chunky),
    SMOKED(R.string.condition_smoked),
    PICKLED(R.string.condition_pickled),
    LARGE(R.string.condition_large),
    SMALL(R.string.condition_small);

    companion object {
        /** Parst die kommagetrennte Speicherform in eine Liste (unbekannte Werte werden ignoriert). */
        fun parse(raw: String?): List<IngredientCondition> =
            raw?.split(',')
                ?.mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                ?.distinct()
                .orEmpty()

        /** Serialisiert eine Auswahl in die kommagetrennte Speicherform (oder null, wenn leer). */
        fun serialize(conditions: Collection<IngredientCondition>): String? =
            conditions.distinct().takeIf { it.isNotEmpty() }?.joinToString(",") { it.name }
    }
}
