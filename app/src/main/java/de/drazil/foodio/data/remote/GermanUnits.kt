package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.MeasurementUnit

/**
 * Übersetzt deutsche Einheiten-Freitexte der Portale in [MeasurementUnit].
 * Gemeinsam genutzt von [ChefkochMapper] (API liefert Einheit getrennt) und vom
 * [IngredientTextParser] (Einheit steckt im Zutaten-Freitext). Die einzige
 * Stelle, die das Einheitenvokabular kennt.
 */
object GermanUnits {

    /** Schlüssel klein geschrieben; Abgleich case-insensitiv über [parse]. */
    private val MAP: Map<String, MeasurementUnit> = mapOf(
        "g" to MeasurementUnit.GRAMM,
        "gr" to MeasurementUnit.GRAMM,
        "gramm" to MeasurementUnit.GRAMM,
        "kg" to MeasurementUnit.KILOGRAMM,
        "ml" to MeasurementUnit.MILLILITER,
        "l" to MeasurementUnit.LITER,
        "liter" to MeasurementUnit.LITER,
        "el" to MeasurementUnit.ESSLOEFFEL,
        "essl" to MeasurementUnit.ESSLOEFFEL,
        "esslöffel" to MeasurementUnit.ESSLOEFFEL,
        "tl" to MeasurementUnit.TEELOEFFEL,
        "teel" to MeasurementUnit.TEELOEFFEL,
        "teelöffel" to MeasurementUnit.TEELOEFFEL,
        "stück" to MeasurementUnit.STUECK,
        "stk" to MeasurementUnit.STUECK,
        "stk." to MeasurementUnit.STUECK,
        "bund" to MeasurementUnit.BUND,
        "packung" to MeasurementUnit.PACKUNG,
        "päckchen" to MeasurementUnit.PACKUNG,
        "pck" to MeasurementUnit.PACKUNG,
        "pck." to MeasurementUnit.PACKUNG,
        "pkg" to MeasurementUnit.PACKUNG,
        "prise" to MeasurementUnit.PRISE,
        "dose" to MeasurementUnit.DOSE,
        "flasche" to MeasurementUnit.FLASCHE,
        "kasten" to MeasurementUnit.KASTEN,
    )

    /** Bekannte Einheit oder `null`, wenn der Text keiner Einheit entspricht. */
    fun parse(raw: String?): MeasurementUnit? =
        raw?.trim()?.lowercase()?.let { MAP[it] }

    /** True, wenn [raw] eine bekannte Einheit ist (für den Freitext-Parser). */
    fun isUnit(raw: String?): Boolean = parse(raw) != null
}
