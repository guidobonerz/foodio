# Bilder

- Auswahl per Foto (CameraX/Intent) oder Galerie (Photo Picker / SAF).
- Bild wird nach Auswahl in den **app-internen Speicher** kopiert
  (`context.filesDir/images/`), Dateiname z. B. `item_<id>_<timestamp>.jpg`.
- In der DB steht nur der relative Pfad.
- Anzeige mit Coil (`AsyncImage`).
- Beim Löschen eines Artikels auch die zugehörige Bilddatei entfernen.
