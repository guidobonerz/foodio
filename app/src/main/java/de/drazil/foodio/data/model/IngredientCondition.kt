package de.drazil.foodio.data.model

/**
 * Zustand einer Zutat / eines Artikels (z. B. „warm", „sauer", „dry"). Wird –
 * wie [MeasurementUnit] – als enum.name gespeichert. Da **mehrere** Zustände
 * möglich sind, liegen sie kommagetrennt in einem String; kein Eintrag bedeutet
 * „kein Zustand". Gemeinsam genutzt von [RecipeIngredient], [PantryItem] und
 * [ShoppingItem].
 */
enum class IngredientCondition(val label: String) {
    RED("rot"),
    GREEN("grün"),
    YELLOW("gelb"),
    SPICY("scharf"),
    BITTER("bitter"),
    SWEET("süss"),
    SOUR("sauer"),
    DRY("trocken"),
    WARM("warm"),
    COLD("kalt"),
    WHISKED("verquirlt"),
    SHAKEN("geschüttelt"),
    GROUND("gemahlen"),
    WHOLE("ganz"),
    CHOPPED("gehackt"),
    HALVED("halbiert"),
    CHUNKY("stückig"),
    SMOKED("geräuchert"),
    PICKLED("eingelegt"),
    LARGE("gross"),
    SMALL("klein");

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
