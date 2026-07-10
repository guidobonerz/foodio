package de.drazil.foodio.data.model

/**
 * Mengeneinheiten für Artikel. Wird in der DB als String (enum.name)
 * gespeichert, damit neue Einheiten ohne DB-Migration ergänzt werden können
 * (siehe docs/conventions.md).
 */
enum class MeasurementUnit(val label: String) {
    LITER("Liter"),
    MILLILITER("Milliliter"),
    GRAMM("Gramm"),
    KILOGRAMM("Kilogramm"),
    STUECK("Stück"),
    KASTEN("Kasten"),
    PACKUNG("Packung"),
    FLASCHE("Flasche"),
    DOSE("Dose"),
    BUND("Bund"),
    ESSLOEFFEL("Esslöffel"),
    TEELOEFFEL("Teelöffel"),
    PRISE("Prise"),

    LEAF("Blatt");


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
