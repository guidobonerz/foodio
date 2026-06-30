# Projektstruktur

```
app/src/main/java/<package>/
├── MyApp.kt                      # Application-Klasse, ObjectBox-Init
├── di/                           # Hilt-Module (optional)
├── data/
│   ├── model/                    # ObjectBox-Entities
│   │   ├── ShoppingItem.kt
│   │   ├── Shop.kt
│   │   └── MeasurementUnit.kt    # Enum der Einheiten
│   ├── repository/
│   │   └── ShoppingRepository.kt
│   ├── backup/
│   │   ├── BackupManager.kt      # Export/Import
│   │   └── BackupDtos.kt         # @Serializable Datenklassen für JSON
│   └── ObjectBox.kt              # BoxStore-Bereitstellung
├── ui/
│   ├── shopping/
│   │   ├── ShoppingListScreen.kt
│   │   ├── ItemEditScreen.kt
│   │   └── ShoppingViewModel.kt
│   ├── shop/                     # Shops verwalten
│   ├── settings/                 # Backup/Import-UI
│   └── theme/
└── util/
```

Paketname-Vorschlag: `com.<deinname>.foodio` (Name frei wählbar; die
Application-ID muss eindeutig sein, falls später im Play Store veröffentlicht).
