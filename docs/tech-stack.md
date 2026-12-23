# Tech-Stack

| Bereich          | Wahl                              | Begründung |
|------------------|-----------------------------------|------------|
| Sprache          | Kotlin                            | Moderne Android-Standardsprache |
| UI               | Jetpack Compose                   | Deklaratives UI, weniger Boilerplate |
| Architektur      | MVVM + Repository                 | Trennt UI, Logik und Daten |
| Asynchronität    | Kotlin Coroutines + Flow          | Reaktive Datenströme aus der DB |
| Datenbank        | **ObjectBox** (NoSQL)             | Aktiv gepflegt, schnelle lokale Objektdatenbank, gute Kotlin-Integration |
| Serialisierung   | kotlinx.serialization (JSON)      | Für Backup/Import |
| Bilder laden     | Coil                              | Compose-natives Bild-Loading |
| Drag-and-drop    | Reorderable (`sh.calvin.reorderable`) | Sortieren in `LazyColumn` inkl. Auto-Scroll |
| DI (optional)    | Hilt                              | Sauberes Bereitstellen von Repository/DB |
| Min. SDK         | **36 (Android 16)**               | Auf Wunsch: nur Android 16+ (siehe Hinweis unten) |
| Target/Compile SDK | 36 (Android 16)                 | Aktuelle Plattform |

## Hinweis zur Mindestversion (minSdk 36)

Die App unterstützt bewusst **nur Android 16 (API 36) und höher**. Das ist eine
sehr restriktive Wahl: Android 16 erschien 2025, sodass aktuell nur ein kleiner
Teil aller Android-Geräte die App installieren kann. Für ein privates Projekt
oder Lernzwecke ist das in Ordnung.

Sollte die App später breiter verteilt werden, `minSdk` auf z. B. 26–30 senken
und `targetSdk`/`compileSdk` weiterhin auf 36 lassen – so läuft die App auf
vielen Geräten und nutzt trotzdem die aktuelle Plattform. Android 16 erzwingt
u. a. **Edge-to-Edge-Darstellung**; das beim UI-Aufbau von Anfang an
berücksichtigen.

## Warum NoSQL und warum ObjectBox?

Anforderung war eine NoSQL-Datenbank. Realm wurde von MongoDB Ende September
2025 eingestellt (End-of-Life) und ist deshalb für ein neues Projekt keine gute
Grundlage mehr. Aktiv gepflegte Alternativen:

- **ObjectBox** – gewählte Lösung. Objektorientierte NoSQL-DB, sehr schnell,
  sehr gute Kotlin-/Android-Anbindung, einfache Einbindung.
- **Couchbase Lite** – Alternative, falls später echte Geräte-Sync-Funktionen
  gebraucht werden. Schemaloser JSON-Dokumentenspeicher, etwas schwergewichtiger.

Solange kein Sync nötig ist, bleibt es bei ObjectBox.
