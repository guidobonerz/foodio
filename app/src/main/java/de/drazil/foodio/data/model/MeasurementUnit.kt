package de.drazil.foodio.data.model

import androidx.annotation.StringRes
import de.drazil.foodio.R

/**
 * Mengeneinheiten für Artikel. Wird in der DB als String (enum.name)
 * gespeichert, damit neue Einheiten ohne DB-Migration ergänzt werden können
 * (siehe docs/conventions.md). Der Anzeigename kommt als String-Ressource
 * ([labelRes]), damit er der App-Sprache folgt.
 */
enum class MeasurementUnit(@param:StringRes val labelRes: Int) {
    LITER(R.string.unit_liter),
    MILLILITER(R.string.unit_milliliter),
    GRAMM(R.string.unit_gram),
    KILOGRAMM(R.string.unit_kilogram),
    STUECK(R.string.unit_piece),
    KASTEN(R.string.unit_crate),
    PACKUNG(R.string.unit_pack),
    FLASCHE(R.string.unit_bottle),
    DOSE(R.string.unit_can),
    BUND(R.string.unit_bunch),
    ESSLOEFFEL(R.string.unit_tablespoon),
    TEELOEFFEL(R.string.unit_teaspoon),
    PRISE(R.string.unit_pinch),

    LEAF(R.string.unit_leaf);


    /**
     * Echte Maßeinheit (Volumen/Gewicht) – im Gegensatz zu Gebinde-Einheiten
     * wie Flasche oder Packung, deren Inhalt zusätzlich in einer Maßeinheit
     * angegeben werden kann.
     */
    val isMeasure: Boolean
        get() = this in MEASURE

    /**
     * Rechnet [quantity] von dieser Einheit nach [target] um. Null, wenn die
     * Einheiten nicht umrechenbar sind (verschiedene Größenarten oder
     * Gebinde-Einheiten ohne festen Umrechnungsfaktor).
     */
    fun convertTo(quantity: Double, target: MeasurementUnit): Double? {
        if (this == target) return quantity
        for (factors in listOf(VOLUME_FACTORS, WEIGHT_FACTORS)) {
            val from = factors[this] ?: continue
            val to = factors[target] ?: return null
            return quantity * from / to
        }
        return null
    }

    companion object {
        /** Maßeinheiten, die als Inhaltsangabe eines Gebindes erlaubt sind. */
        val MEASURE: List<MeasurementUnit> = listOf(LITER, MILLILITER, GRAMM, KILOGRAMM)

        /** Umrechnungsfaktoren zur Basiseinheit Milliliter bzw. Gramm. */
        private val VOLUME_FACTORS = mapOf(LITER to 1000.0, MILLILITER to 1.0)
        private val WEIGHT_FACTORS = mapOf(KILOGRAMM to 1000.0, GRAMM to 1.0)

        /** Robustes Parsen aus dem gespeicherten String; Fallback auf STUECK. */
        fun fromName(raw: String?): MeasurementUnit =
            entries.firstOrNull { it.name == raw } ?: STUECK
    }
}
