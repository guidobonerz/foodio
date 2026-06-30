# Konventionen

- **Sprache im Code:** Englische Bezeichner (Klassen, Variablen). Nutzer-Texte
  (UI-Strings) deutsch, ausgelagert in `strings.xml`.
- **Keine Geschäftslogik in Composables.** Logik gehört ins ViewModel/Repository.
- **DB nur über Repository.** Kein direkter ObjectBox-Zugriff aus UI/ViewModel.
- **Keine Hardcoded-Strings** in der UI – alles über Ressourcen.
- **Nullable bewusst einsetzen:** optionale Felder (Bild, Shop) sind nullable.
- **Einheiten erweitern:** nur das Enum `MeasurementUnit` ergänzen, keine
  Migration nötig (da als String gespeichert).
- Vor neuen Abhängigkeiten kurz prüfen, ob sie aktiv gepflegt sind.
