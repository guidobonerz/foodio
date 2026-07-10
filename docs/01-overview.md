# Projektüberblick

Eine Android-App für den Alltag, die zwei Dinge verbindet:

1. **Einkaufen** – verwalten, was eingekauft werden muss.
2. **Rezepte** – Rezepte speichern und (später) mit dem Einkauf verknüpfen.

Die App ist **lokal-zuerst** (local-first): Alle Daten liegen auf dem Gerät,
es ist kein Konto und keine Internetverbindung nötig. Der Nutzer kann seine
Daten als Backup sichern und wieder importieren.

Umgesetzt sind inzwischen das **Waren-Modul** (Einkaufsliste und Vorrat unter
einem Dach, getrennt über Tabs), das **Rezepte-Modul**, das **Kochportal**
(Rezeptsuche in externen Portalen) und ein app-weiter **Barcode-Scan**.
Details in [Module](modules.md). Einzig der Produkt-Lookup beim Barcode-Scan
und die Kochportal-Suche brauchen eine Internetverbindung.
