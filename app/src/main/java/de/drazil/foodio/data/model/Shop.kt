package de.drazil.foodio.data.model

import io.objectbox.annotation.Entity
import io.objectbox.annotation.Id

/**
 * Ein Einkaufsort (z. B. „REWE", „Bauernmarkt"). Eigenständiges Objekt,
 * damit Shops wiederverwendbar sind.
 */
@Entity
data class Shop(
    @Id var id: Long = 0,
    var name: String = "",
    var note: String? = null
)
