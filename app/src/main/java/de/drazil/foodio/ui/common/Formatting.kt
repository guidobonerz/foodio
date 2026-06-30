package de.drazil.foodio.ui.common

/** Menge ohne überflüssige Nachkommastellen (2.0 -> "2", 1.5 -> "1.5"). */
fun formatQuantity(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
