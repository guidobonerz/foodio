# Projektüberblick

Eine Android-App für den Alltag, die zwei Dinge verbindet:

1. **Einkaufen** – verwalten, was eingekauft werden muss.
2. **Rezepte** – Rezepte speichern und (später) mit dem Einkauf verknüpfen.

Die App ist **lokal-zuerst** (local-first): Alle Daten liegen auf dem Gerät,
es ist kein Konto und keine Internetverbindung nötig. Der Nutzer kann seine
Daten als Backup sichern und wieder importieren.

Die App ist **zweisprachig** (Deutsch/Englisch): Beim Start folgt sie der
Systemsprache; über den Menüeintrag „Sprache" (Überlaufmenü, zwischen
„Einstellungen" und „Über Foodio") lässt sich die Sprache per Bottom-Sheet
fest wählen. Umgesetzt über per-App-Locales (`LocaleManager`), die Wahl persistiert
das System selbst.

Umgesetzt sind inzwischen das **Waren-Modul** (Einkaufsliste und Vorrat unter
einem Dach, getrennt über Tabs), das **Rezepte-Modul**, das **Kochportal**
(Rezeptsuche in externen Portalen), ein app-weiter **Barcode-Scan** und das
**Teilen per Bluetooth** (Rezepte und Einkaufsliste zwischen zwei Geräten).
Details in [Module](modules.md). Einzig der Produkt-Lookup beim Barcode-Scan
und die Kochportal-Suche brauchen eine Internetverbindung.
