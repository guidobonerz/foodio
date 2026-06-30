# Backup & Import

Ziel: Der Nutzer kann seine kompletten Daten sichern und auf demselben oder
einem anderen Gerät wiederherstellen.

**Format:** Eine **ZIP-Datei**, die enthält:
- `data.json` – alle Artikel und Shops, serialisiert mit kotlinx.serialization.
- `images/` – alle hinterlegten Bilddateien.

Damit bleiben auch die Bilder im Backup erhalten (reines JSON würde sie verlieren).

**Export (`BackupManager.export`):**
1. Alle Entities aus ObjectBox lesen.
2. In serialisierbare DTOs umwandeln (siehe `BackupDtos.kt`).
3. DTOs nach `data.json` serialisieren.
4. `data.json` + alle Bilddateien in eine ZIP packen.
5. Über das **Storage Access Framework** den Speicherort vom Nutzer wählen
   lassen (`ACTION_CREATE_DOCUMENT`, MIME `application/zip`).
   Kein Schreiben in feste Pfade ohne Nutzerauswahl.

**Import (`BackupManager.import`):**
1. ZIP über SAF auswählen lassen (`ACTION_OPEN_DOCUMENT`).
2. Entpacken, `data.json` deserialisieren.
3. Bilder in den app-internen Speicher kopieren, Pfade in den DTOs anpassen.
4. **Importstrategie vorher abfragen:** *Ersetzen* (DB leeren, dann einspielen)
   oder *Zusammenführen* (anhängen). Default: nachfragen.
5. DTOs in ObjectBox-Entities umwandeln und speichern.

**Wichtig:**
- DTOs (`@Serializable`) von den ObjectBox-Entities trennen, damit das
  Backup-Format stabil bleibt, auch wenn sich das DB-Modell ändert.
- Backup ein Feld `schemaVersion` mitgeben, um künftige Formatänderungen
  migrierbar zu machen.

```kotlin
@Serializable
data class BackupFile(
    val schemaVersion: Int = 1,
    val exportedAt: Long,
    val shops: List<ShopDto>,
    val items: List<ShoppingItemDto>
)
```
