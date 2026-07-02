package de.drazil.foodio.data.remote

/**
 * Kleine Helfer, um HTML-Schnipsel in lesbaren Klartext zu wandeln (Tags
 * entfernen, Entities auflösen). Genutzt von [BellaCucinaSource] /
 * [BellaCucinaParser] beim Aufbereiten der Rezeptseiten.
 */
object HtmlText {

    private val BR = Regex("(?i)<br\\s*/?>")
    private val BLOCK_END = Regex("(?i)</(p|li|div|h[1-6]|tr)>")
    private val TAG = Regex("<[^>]+>")
    private val NUMERIC = Regex("&#(\\d+);")
    private val HEX = Regex("&#[xX]([0-9a-fA-F]+);")
    private val SPACES = Regex("[ \\t]+")
    private val LINE_EDGES = Regex(" *\n *")
    private val BLANK_LINES = Regex("\n{3,}")

    /** Entfernt Tags, wandelt Block-/Zeilenenden in Zeilenumbrüche, löst Entities. */
    fun stripHtml(html: String): String =
        html.replace(BR, "\n")
            .replace(BLOCK_END, "\n")
            .replace(TAG, " ")
            .let(::unescape)
            .replace(SPACES, " ")
            .replace(LINE_EDGES, "\n")
            .replace(BLANK_LINES, "\n\n")
            .trim()

    /** Löst gängige benannte sowie numerische HTML-Entities auf. */
    fun unescape(text: String): String {
        var s = text
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#039;", "'")
            .replace("&nbsp;", " ")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
        s = NUMERIC.replace(s) { runCatching { it.groupValues[1].toInt().toChar().toString() }.getOrDefault(it.value) }
        s = HEX.replace(s) { runCatching { it.groupValues[1].toInt(16).toChar().toString() }.getOrDefault(it.value) }
        return s
    }
}
