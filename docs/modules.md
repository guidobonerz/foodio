# Module

Die App besteht aus drei Modulen in der Bottom-Bar – **Waren**, **Rezepte**,
**Kochportal** – plus einem app-weiten **Barcode-Scan** als vierte Zelle der
Leiste (Aktion, kein Navigationsziel).

## Waren-Modul

Vereint Einkaufsliste und Vorrat unter einem Dach, getrennt über zwei Tabs.
**Der Einkauf-Tab ist der Standard.**

### Tab „Einkauf" (Einkaufsliste)

**Artikel anlegen und auswählen**
- Nutzer trägt einen Artikel ein (z. B. „Milch", „Tomaten").
- Bereits vorhandene Artikel sind wieder auswählbar (Vorschläge aus früheren
  Einträgen über den zentralen Namenskatalog), damit man nicht alles neu tippt.

**Menge und Einheit**
- Zu jedem Artikel: eine **Menge** (Zahl) und eine **Einheit**.
- Einheiten sind als Enum hinterlegt, u. a.:
  Liter, Milliliter, Gramm, Kilogramm, Stück, Kasten, Packung, Flasche, Dose,
  Bund. Die Liste ist erweiterbar (siehe [Konventionen](conventions.md)).
- Bei Gebinde-Einheiten (Flasche, Packung, …) optional der **Gebinde-Inhalt**
  (z. B. 1 Flasche à 0,75 Liter) – identisch zum Vorrat; Artikel und Vorrat
  teilen sich ein gemeinsames Bearbeiten-Panel mit denselben Feldern. Beim
  Abhaken wandert der Gebinde-Inhalt mit in den Vorrat.

**Shop hinterlegen**
- Pro Artikel kann ein Shop zugeordnet werden, wo man ihn bekommt
  (z. B. „REWE", „Bauernmarkt").
- Shops sind eigene Objekte und wiederverwendbar (gemeinsamer Stamm mit dem
  Vorrat).
- Im Bearbeiten-Panel lassen sich Shops anlegen **und löschen** (mit
  Rückfrage). Beim Löschen wird die Zuordnung auf allen Artikeln und
  Vorrat-Einträgen gelöst; die Einträge selbst bleiben erhalten.
- **Nur im Einkauf-Tab wird die Liste nach Shop gruppiert**: Artikel ohne Shop
  zuerst, dann je Shop ein Abschnitt mit Kopfzeile.

**Sortieren**
- Das Sortier-Symbol in der Top-Bar schaltet den Sortiermodus ein und aus.
  Darin zeigt jede offene Zeile einen Ziehgriff (statt des Aktions-Menüs).
- Verschoben wird **innerhalb eines Abschnitts** (Shop, Lebensmittel bzw.
  Non-Food); Shop und Non-Food ändert man im Bearbeiten-Panel.
- Die Reihenfolge bleibt gespeichert, auch außerhalb des Sortiermodus. Neue
  Artikel stehen oben in ihrem Abschnitt.

**Non-Food**
- Artikel und Vorrat-Einträge können als **Non-Food** markiert werden (z. B.
  Spülmittel) – Checkbox im gemeinsamen Bearbeiten-Panel.
- In beiden Listen stehen Non-Food-Einträge in einem eigenen Abschnitt unter
  der Überschrift „Non-Food"; im Einkauf-Tab **innerhalb** jeder Shop-Gruppe
  (Lebensmittel zuerst, dann Non-Food), im Vorrat am Ende der Liste.
- Die Markierung wandert überall mit: beim Abhaken in den Vorrat, beim
  „Auf die Einkaufsliste"-Setzen, beim „Vorrat aufgebraucht"-Nachkauf und
  beim Barcode-Scan.

**Status / Abhaken**
- Artikel kann als „erledigt" / „im Wagen" markiert werden.
- Abhaken = gekauft: Die Menge wird auf passende Vorrat-Einträge verbucht
  (inkl. Einheiten-Umrechnung); fehlt der Artikel im Vorrat, wird er dort neu
  angelegt – ein hinterlegter Shop wandert mit. Zurücknehmen zieht die Menge
  wieder ab.

**Einkaufsliste teilen**
- Die offene Einkaufsliste lässt sich per **QR-Code** auf ein anderes Gerät
  übertragen: QR-Symbol in der Top-Bar zeigt den Code, das Scan-Symbol
  daneben liest ihn auf dem Zielgerät ein. Alternativ per Bluetooth (siehe
  „Teilen per Bluetooth").
- Import ist ein Merge: Artikel, die mit gleichem Namen und gleicher Einheit
  schon offen auf der Liste stehen, werden übersprungen. Passt die Liste
  nicht in einen QR-Code, verweist das Sheet auf Bluetooth.

### Tab „Vorrat" (Vorrat zu Hause)

- Einträge mit Menge, Einheit, optionalen Zuständen und optionalem
  **Gebinde-Inhalt** (z. B. 1 Flasche à 0,75 Liter).
- Auch Vorrat-Einträge können einen **Shop** hinterlegt haben (wo man
  nachkauft); die Liste bleibt aber bewusst flach (alphabetisch) – nach Shop
  gruppiert wird nur der Einkauf.
- Einträge lassen sich per Aktions-Menü auf die Einkaufsliste setzen (Menge 1
  in ihrer Einheit, Shop wandert mit).
- Der Vorrat steuert, welche Zutaten beim Übernehmen aus Rezepten **nicht**
  auf die Einkaufsliste gesetzt werden (Abgleich über den Namen).
- **Inventur** (über die Top-Bar): Bestand durchgehen, Mengen direkt anpassen,
  Gezähltes abhaken.
- **Vorrat aufgebraucht** (Einstellung): Fällt die Menge eines Eintrags auf 0
  (Bearbeiten-Panel oder Inventur), kann die App ihn automatisch mit der
  **letzten Menge** auf die Einkaufsliste setzen, per Dialog nachfragen oder
  nichts tun (Standard). Shop, Zustände und Gebinde-Inhalt wandern mit.

## Barcode-Scan (Bottom-Bar)

- Der Scan-Button sitzt app-weit in der Bottom-Bar und scannt Produktcodes
  (EAN-8/13, UPC-A/E) auf der Verpackung.
- Das Produkt wird bei **Open Food Facts** nachgeschlagen; ein Sheet zeigt
  alle Details (Bild, Marke, Gebinde, Nutri-Score, Zutaten …).
- Der Nutzer wählt das Ziel: **„In den Einkaufswagen"** oder **„In den
  Vorrat"**. Beim Vorrat wird auf vorhandene Einträge gleichen Namens
  aufsummiert, sonst neu angelegt.
- Liefert die Datenbank einen Laden (`stores`), wird der erste Eintrag als
  Shop angelegt bzw. wiederverwendet und dem Artikel/Vorratseintrag
  zugeordnet.
- **Non-Food-Erkennung:** Über den `product_type` der Datenbank (alles außer
  „food", z. B. „beauty"/„product") bzw. – falls der fehlt – über typische
  Non-Food-Schlagwörter in den Kategorien wird geschätzt, ob das Produkt
  Non-Food ist. Das Sheet zeigt die Einordnung an; der übernommene Eintrag
  landet damit im Non-Food-Abschnitt (im Bearbeiten-Panel korrigierbar).

## Teilen per Bluetooth

- Rezepte und die Einkaufsliste lassen sich direkt zwischen zwei Geräten mit
  Foodio übertragen (klassisches Bluetooth/RFCOMM, ohne Internet).
- **Senden:** einzelnes Rezept über das Bluetooth-Symbol in der Top-Bar der
  Rezept-Detailansicht oder über das Aktions-Menü der Rezeptliste („Per
  Bluetooth senden"); die offene Einkaufsliste über das Bluetooth-Symbol in
  der Top-Bar des Einkauf-Tabs. Ein Sheet listet die gekoppelten
  Smartphones/Tablets (andere Geräte wie Lautsprecher oder Drucker werden
  über die Bluetooth-Geräteklasse ausgeblendet), ein Tipp sendet.
- **Empfangen:** app-weit über „Per Bluetooth empfangen" im Überlaufmenü. Das
  Sheet lauscht, solange es offen ist, und importiert, was ankommt – Rezepte
  in die Sammlung, Artikel auf die Einkaufsliste. Über „Dieses Gerät sichtbar
  machen" wird das Gerät für 2 Minuten auffindbar, damit das andere es in den
  Bluetooth-Einstellungen koppeln kann.
- Fehlermeldungen unterscheiden: Zielgerät nicht erreichbar (lauscht nicht /
  außer Reichweite), Übertragung unterbrochen, Daten unlesbar.
- Import ist immer ein **Merge**: Rezepte mit gleichem Titel bzw. offene
  Artikel mit gleichem Namen und gleicher Einheit werden als Duplikat
  übersprungen. Shops wandern über den Namen mit (wiederverwendet oder neu
  angelegt); Bilder werden nicht übertragen.
- Nur zwischen **gekoppelten** Geräten (Koppeln in den System-Einstellungen);
  eine Gerätesuche gibt es nicht. Nötig sind die Berechtigungen
  `BLUETOOTH_CONNECT` und – nur für das Sichtbar-Machen – `BLUETOOTH_ADVERTISE`
  (beide „Geräte in der Nähe").

## Rezepte-Modul

- Rezepte mit Titel, Portionen, Schwierigkeit, Zubereitungszeit, Bewertung,
  formatierten Zubereitungsschritten und Zutaten – optional gegliedert in
  **Etappen** (z. B. Vorteig/Hauptteig) mit eigener Warte-/Ruhezeit.
- Portionen-Skalierung in der Detailansicht; Zutaten mit Zuständen,
  Alternativen und Gebinde-Inhalt.
- **Mengen-Platzhalter im Zubereitungstext:** Im Editor kann über den
  „#"-Knopf neben der Formatierungsleiste ein Verweis auf eine Zutat
  (`{{Zutatname}}`) in den Text gesetzt werden. In der Anzeige (und beim
  Drucken) wird der Platzhalter durch die auf die gewählten Portionen
  skalierte Menge samt Einheit und Zutatname ersetzt (`{{Banane}}` ⇒ „3 Stück
  Banane") – ändert man die Portionen, ändern sich die Mengen im Text mit.
  Gewählt werden die Portionen im Zutaten-Tab; der Wert gilt für beide Tabs. Der
  Verweis erfolgt über den Zutatnamen; passt keiner, bleibt der Name als Text
  stehen. Gespeichert wird nur der Roh-Token (Teil des Steps-Texts), keine
  Modelländerung nötig.
- **Zutaten übernehmen:** Zutaten eines Rezepts auf einen Klick in die
  Einkaufsliste; was laut Vorrat vorhanden ist, ist vorab abgewählt. Hat ein
  Vorrat-Eintrag gleichen Namens einen Shop hinterlegt, wird er als
  bevorzugter Shop übernommen – die Artikel landen damit gruppiert in der
  Einkaufsliste.
- Export/Import als JSON, Übertragung einzelner Rezepte per QR-Code oder
  Bluetooth, Drucken als PDF.

## Kochportal-Modul

- Rezeptsuche über mehrere Portale (Chefkoch, Bella Cucina, Kochbar,
  DasKochrezept, Essen & Trinken, Marcel Paa, Küchengötter, …) mit Filtern
  (Ernährung, Zeit, Schwierigkeit, Bewertung).
- Gefundene Rezepte lassen sich in die eigene Sammlung übernehmen.
