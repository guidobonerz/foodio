# Datenbank (ObjectBox)

- Initialisierung in der `Application`-Klasse, `BoxStore` einmalig erzeugen.
- Zugriff ausschließlich über das Repository.
- Lesen reaktiv über ObjectBox-Queries als `Flow`, damit die UI automatisch
  aktualisiert wird.

```kotlin
// Beispiel im Repository
fun observeItems(): Flow<List<ShoppingItem>> =
    box.query().order(ShoppingItem_.createdAt).build()
        .flow() // ObjectBox-Kotlin-Flow-Erweiterung
```
