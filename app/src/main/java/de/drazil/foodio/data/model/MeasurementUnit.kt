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
    PRISE("Prise");

    /**
     * Echte Maßeinheit (Volumen/Gewicht) – im Gegensatz zu Gebinde-Einheiten
     * wie Flasche oder Packung, deren Inhalt zusätzlich in einer Maßeinheit
     * angegeben werden kann.
     */
    val isMeasure: Boolean
        get() = this in MEASURE

    companion object {
        /** Maßeinheiten, die als Inhaltsangabe eines Gebindes erlaubt sind. */
        val MEASURE: List<MeasurementUnit> = listOf(LITER, MILLILITER, GRAMM, KILOGRAMM)

        /** Robustes Parsen aus dem gespeicherten String; Fallback auf STUECK. */
        fun fromName(raw: String?): MeasurementUnit =
            entries.firstOrNull { it.name == raw } ?: STUECK
    }
}
