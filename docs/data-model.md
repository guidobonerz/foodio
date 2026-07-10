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
    BUND("Bund")
}
```

Hinweise:
- `unit` wird als String (`enum.name`) gespeichert, damit neue Einheiten ohne
  DB-Migration ergänzt werden können.
- `ToOne<Shop>` ist optional – weder Artikel noch Vorrat-Eintrag brauchen
  einen Shop. Beide teilen sich denselben Shop-Stamm; nach Shop **gruppiert**
  wird nur die Einkaufsliste (siehe [Module](modules.md)).
- Bilder liegen **nicht** in der DB, nur der Pfad. Siehe [Bilder](images.md).
