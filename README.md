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

foodio ist zweisprachig (Deutsch/Englisch): Beim Start folgt die App der
Systemsprache; über den Menüeintrag *Sprache* lässt sich die Sprache fest
wählen.

Voraussetzung: Android 16 (API 36) oder neuer.

## Screenshots

| Einkauf | Vorrat | Aktions-Menü | Rezepte | Rezept-Detail | Kochtimer | Kochportal |
|:--:|:--:|:--:|:--:|:--:|:--:|:--:|
| <img src="images/Screenshot_20260716-100638.png" alt="Einkaufsliste, nach Shops gruppiert" width="140"> | <img src="images/Screenshot_20260716-073330.png" alt="Waren-Modul, Tab Vorrat" width="140"> | <img src="images/Screenshot_20260716-073352.png" alt="Aktions-Menü eines Vorrat-Eintrags" width="140"> | <img src="images/Screenshot_20260716-073417.png" alt="Rezeptliste" width="140"> | <img src="images/Screenshot_20260716-073435.png" alt="Rezept-Detail mit Portionen-Skalierung" width="140"> | <img src="images/Screenshot_20260724-170432.png" alt="Kochtimer in der Rezept-Detailansicht" width="140"> | <img src="images/Screenshot_20260716-073459.png" alt="Rezeptsuche im Kochportal" width="140"> |

## Kurzanleitung

Die Bottom-Bar führt zu den drei Modulen; die vierte Zelle ist der Barcode-Scan.

**Waren** – Einkauf und Vorrat unter einem Dach, getrennt über zwei Tabs.

- Im Tab *Einkauf* Artikel mit Menge, Einheit und optionalem Shop anlegen.
  Bereits benutzte Namen werden vorgeschlagen. Die Liste ist nach Shop
  gruppiert, Artikel ohne Shop stehen oben.
- Einträge lassen sich als **Non-Food** markieren (z. B. Spülmittel) und stehen
  dann in beiden Listen in einem eigenen Abschnitt *Non-Food* – im Einkauf
  innerhalb jeder Shop-Gruppe, im Vorrat am Ende. Die Markierung wandert beim
  Abhaken, Nachkaufen und Scannen automatisch mit.
- Einen Artikel **abhaken** heißt „gekauft": Die Menge wird auf den Vorrat
  verbucht (inklusive Einheiten-Umrechnung), fehlt der Artikel dort, wird er neu
  angelegt. Das Häkchen zurücknehmen zieht die Menge wieder ab.
- Der Tab *Vorrat* zeigt den Bestand. Über die Top-Bar startet die **Inventur**,
  um Mengen durchzugehen und anzupassen. Aus dem Aktions-Menü landet ein Eintrag
  wieder auf der Einkaufsliste.
- Fällt die Menge eines Vorrat-Eintrags auf 0, kann foodio ihn automatisch mit
  der letzten Menge auf die Einkaufsliste setzen, vorher nachfragen oder nichts
  tun – einstellbar unter *Einstellungen → Vorrat aufgebraucht*.

**Barcode-Scan** – den Code auf der Verpackung scannen. Das Produkt wird bei
Open Food Facts nachgeschlagen; im Sheet wählt man *In den Einkaufswagen* oder
*In den Vorrat*. Anhand der Produktdaten erkennt foodio, ob es sich um ein
Non-Food-Produkt handelt, und ordnet den Eintrag entsprechend ein.

**Rezepte** – Titel, Portionen, Zutaten und formatierte Zubereitungsschritte,
optional gegliedert in Etappen (z. B. Vorteig/Hauptteig).

- In der Detailansicht die **Portionen** ändern: Alle Zutatenmengen skalieren
  mit.
- Im Editor setzt der „#"-Knopf einen **Mengen-Platzhalter** auf eine Zutat in
  den Zubereitungstext. Beim Anzeigen und Drucken steht dort die passende Menge
  („3 Stück Banane") – und sie ändert sich mit den Portionen.
- **Zutaten übernehmen** setzt die Zutaten auf die Einkaufsliste; was laut
  Vorrat schon da ist, ist vorab abgewählt.
- Der **Kochtimer** in der Top-Bar der Detailansicht zählt Stunden, Minuten
  und Sekunden herunter – auch bei geschlossenem Timer-Sheet. Ist die Zeit
  abgelaufen, blinkt das Timer-Symbol rot.
- Rezepte lassen sich als JSON exportieren und importieren, einzeln per
  QR-Code übertragen und als PDF drucken.

**Kochportal** – Rezepte in externen Portalen (Chefkoch, Bella Cucina, Kochbar,
DasKochrezept, …) suchen, nach Ernährung, Zeit, Schwierigkeit und Bewertung
filtern und in die eigene Sammlung übernehmen.

**Einstellungen** – über das Drei-Punkte-Menü oben rechts.

- *Display anlassen*: wie lange das Display ohne Eingabe anbleibt, während
  foodio geöffnet ist.
- *Vorrat aufgebraucht*: Reaktion, wenn ein Vorrat-Eintrag auf 0 fällt (nichts
  tun, nachfragen oder automatisch auf die Einkaufsliste).
- *Sprache*: eigener Menüeintrag – Systemsprache folgen oder fest Deutsch bzw.
  Englisch wählen; die Wahl bleibt über App-Neustarts erhalten.
- *Über Foodio*: eigener Menüeintrag mit Logo, installierter Version und
  Update-Prüfung gegen das jüngste GitHub-Release.

## Installation & Updates

Die App wird als signiertes APK über die
[GitHub-Releases](https://github.com/guidobonerz/foodio/releases) verteilt
(kein Play Store). Beim ersten Sideload verlangt Android, „unbekannte Apps"
für den Browser zu erlauben; die Play-Protect-Warnung mit „Trotzdem
installieren" bestätigen.

foodio prüft beim App-Start (und im „Über Foodio"-Dialog), ob auf GitHub ein
neueres Release liegt, und bietet den Download direkt an. Versionsnummer und
`versionCode` werden beim Release-Build aus dem Git-Tag abgeleitet (`v2.0.8`
⇒ Version 2.0.8, versionCode 20008), sodass sich jedes Release über das
vorherige installieren lässt.

Hinweis für Entwickler: Debug-Builds haben eine eigene Anwendungs-ID
(`de.drazil.foodio.debug`) und lassen sich parallel zum installierten Release
auf demselben Gerät betreiben.

## Bauen

```bash
./gradlew installDebug   # auf verbundenem Gerät/Emulator installieren
./gradlew test           # Unit-Tests
```

Ein Release entsteht durch Pushen eines Tags `v*` (z. B. `v2.0.9`): GitHub
Actions baut das signierte APK und hängt es an das Release (siehe
[.github/workflows/release.yml](.github/workflows/release.yml)).

Weitere Details – Architektur, Datenmodell, Konventionen – stehen in
[docs/](docs/) und in [CLAUDE.md](CLAUDE.md).
