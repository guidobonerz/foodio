<p align="center">
  <img src="logo.png" alt="foodio" width="220">
</p>

# foodio
shoppinglist, food and recipe manager

foodio ist eine Android-App für den Alltag: Sie verbindet den **Einkauf**, den
**Vorrat zu Hause** und die eigene **Rezeptsammlung**. Die App ist
lokal-zuerst – alle Daten liegen auf dem Gerät, es braucht weder ein Konto noch
eine Internetverbindung. Nur der Produkt-Lookup beim Barcode-Scan und die Suche
im Kochportal gehen online.

Voraussetzung: Android 16 (API 36) oder neuer.

## Kurzanleitung

Die Bottom-Bar führt zu den drei Modulen; die vierte Zelle ist der Barcode-Scan.

**Waren** – Einkauf und Vorrat unter einem Dach, getrennt über zwei Tabs.

- Im Tab *Einkauf* Artikel mit Menge, Einheit und optionalem Shop anlegen.
  Bereits benutzte Namen werden vorgeschlagen. Die Liste ist nach Shop
  gruppiert, Artikel ohne Shop stehen oben.
- Einen Artikel **abhaken** heißt „gekauft": Die Menge wird auf den Vorrat
  verbucht (inklusive Einheiten-Umrechnung), fehlt der Artikel dort, wird er neu
  angelegt. Das Häkchen zurücknehmen zieht die Menge wieder ab.
- Der Tab *Vorrat* zeigt den Bestand. Über die Top-Bar startet die **Inventur**,
  um Mengen durchzugehen und anzupassen. Aus dem Aktions-Menü landet ein Eintrag
  wieder auf der Einkaufsliste.

**Barcode-Scan** – den Code auf der Verpackung scannen. Das Produkt wird bei
Open Food Facts nachgeschlagen; im Sheet wählt man *In den Einkaufswagen* oder
*In den Vorrat*.

**Rezepte** – Titel, Portionen, Zutaten und formatierte Zubereitungsschritte,
optional gegliedert in Etappen (z. B. Vorteig/Hauptteig).

- In der Detailansicht die **Portionen** ändern: Alle Zutatenmengen skalieren
  mit.
- Im Editor setzt der „#"-Knopf einen **Mengen-Platzhalter** auf eine Zutat in
  den Zubereitungstext. Beim Anzeigen und Drucken steht dort die passende Menge
  („3 Stück Banane") – und sie ändert sich mit den Portionen.
- **Zutaten übernehmen** setzt die Zutaten auf die Einkaufsliste; was laut
  Vorrat schon da ist, ist vorab abgewählt.
- Rezepte lassen sich als JSON exportieren und importieren, einzeln per
  QR-Code übertragen und als PDF drucken.

**Kochportal** – Rezepte in externen Portalen (Chefkoch, Bella Cucina, Kochbar,
DasKochrezept, …) suchen, nach Ernährung, Zeit, Schwierigkeit und Bewertung
filtern und in die eigene Sammlung übernehmen.

## Bauen

```bash
./gradlew installDebug   # auf verbundenem Gerät/Emulator installieren
./gradlew test           # Unit-Tests
```

Weitere Details – Architektur, Datenmodell, Konventionen – stehen in
[docs/](docs/) und in [CLAUDE.md](CLAUDE.md).
