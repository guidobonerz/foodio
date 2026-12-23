# Datenmodell

ObjectBox-Entities. Beispiel als Orientierung – Felder bei Bedarf ergänzen.

```kotlin
@Entity
data class ShoppingItem(
    @Id var id: Long = 0,
    var name: String = "",
    var quantity: Double = 1.0,
    var unit: String = MeasurementUnit.STUECK.name, // Enum als String gespeichert
    var imagePath: String? = null,                  // relativer Pfad im App-Speicher
    var isDone: Boolean = false,
    var conditions: String? = null,                 // Zustände (kommagetrennt)
    var contentQuantity: Double? = null,            // Inhalt eines Gebindes …
    var contentUnit: String? = null,                // … in dieser Maßeinheit
    var isNonFood: Boolean = false,                 // Non-Food (eigener Listen-Abschnitt)
    var sortOrder: Int = 0,                         // manuelle Reihenfolge (0 = nicht einsortiert)
    var createdAt: Long = System.currentTimeMillis()
) {
    lateinit var shop: ToOne<Shop>                   // optionale Shop-Zuordnung
}

@Entity
data class PantryItem(
    @Id var id: Long = 0,
    var name: String = "",
    var quantity: Double = 1.0,
    var unit: String = MeasurementUnit.STUECK.name,
    var conditions: String? = null,                 // Zustände (kommagetrennt)
    var contentQuantity: Double? = null,            // Inhalt eines Gebindes …
    var contentUnit: String? = null,                // … in dieser Maßeinheit
    var isNonFood: Boolean = false,                 // Non-Food (eigener Listen-Abschnitt)
    var createdAt: Long = System.currentTimeMillis()
) {
    lateinit var shop: ToOne<Shop>                   // optionale Shop-Zuordnung
}

@Entity
data class Shop(
    @Id var id: Long = 0,
    var name: String = "",
    var note: String? = null
)

// Anzeigename als String-Ressource, damit er der App-Sprache folgt
// (Deutsch/Englisch, siehe docs/conventions.md).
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
    BUND(R.string.unit_bunch)
}
```

Hinweise:
- `unit` wird als String (`enum.name`) gespeichert, damit neue Einheiten ohne
  DB-Migration ergänzt werden können.
- `ToOne<Shop>` ist optional – weder Artikel noch Vorrat-Eintrag brauchen
  einen Shop. Beide teilen sich denselben Shop-Stamm; nach Shop **gruppiert**
  wird nur die Einkaufsliste (siehe [Module](modules.md)).
- Bilder liegen **nicht** in der DB, nur der Pfad. Siehe [Bilder](images.md).
