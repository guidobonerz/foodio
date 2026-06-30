# Module

## Einkaufswagen-Modul (erste Ausbaustufe)

Das Herzstück der ersten Version. Funktionen:

**Artikel anlegen und auswählen**
- Nutzer trägt einen Artikel ein (z. B. „Milch", „Tomaten").
- Bereits vorhandene Artikel sollen wieder auswählbar sein (Vorschläge aus
  früheren Einträgen), damit man nicht alles neu tippt.

**Menge und Einheit**
- Zu jedem Artikel: eine **Menge** (Zahl) und eine **Einheit**.
- Einheiten sind als Enum hinterlegt, u. a.:
  Liter, Milliliter, Gramm, Kilogramm, Stück, Kasten, Packung, Flasche, Dose,
  Bund. Die Liste ist erweiterbar (siehe [Konventionen](conventions.md)).

**Bild hinterlegen**
- Optional kann pro Artikel ein Bild gespeichert werden (Foto oder aus Galerie).
- Bild wird im app-internen Speicher abgelegt; in der DB steht nur der Pfad/Name.

**Shop hinterlegen**
- Pro Artikel kann ein Shop zugeordnet werden, wo man ihn bekommt
  (z. B. „REWE", „Bauernmarkt").
- Shops sind eigene Objekte und wiederverwendbar.

**Status / Abhaken**
- Artikel kann als „erledigt" / „im Wagen" markiert werden.

## Rezepte-Modul (geplant, noch nicht umsetzen)

Grobe Richtung für später:
- Rezept mit Titel, Zutatenliste (Artikel + Menge + Einheit), Schritten, Bild.
- Zutaten eines Rezepts auf einen Klick in die Einkaufsliste übernehmen.
- Wiederverwendung der `MeasurementUnit`- und Artikel-Strukturen.

Dieses Modul wird in der ersten Ausbaustufe **nicht** gebaut. Datenmodelle so
entwerfen, dass eine spätere Erweiterung leichtfällt (z. B. Einheiten und
Artikel zentral halten).
