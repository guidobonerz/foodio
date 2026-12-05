# Projektstruktur

Paketname: `de.drazil.foodio`. Stand nach Konsolidierung von Einkauf und
Vorrat im Waren-Modul.

```
app/src/main/java/de/drazil/foodio/
├── FoodioApp.kt                  # Application-Klasse, ObjectBox-Init
├── MainActivity.kt
├── PortraitCaptureActivity.kt    # Hochkant-Capture für den Barcode-Scan
├── di/
│   └── ServiceLocator.kt         # manueller DI-Container (statt Hilt)
├── data/
│   ├── ObjectBox.kt              # BoxStore-Bereitstellung
│   ├── model/                    # ObjectBox-Entities + Enums
│   │   ├── ShoppingItem.kt       # Artikel (mit ToOne<Shop>)
│   │   ├── PantryItem.kt         # Vorrat (mit ToOne<Shop>)
│   │   ├── Shop.kt
│   │   ├── Recipe.kt / RecipeStage.kt / RecipeIngredient.kt
│   │   ├── MeasurementUnit.kt    # Enum der Einheiten
│   │   └── IngredientCondition.kt
│   ├── repository/
│   │   ├── ShoppingRepository.kt # Artikel + Shops (findOrCreateShop)
│   │   ├── PantryRepository.kt   # Vorrat inkl. Mengen-Verbuchung
│   │   ├── RecipeRepository.kt
│   │   ├── ItemCatalogRepository.kt  # zentrale Namensvorschläge
│   │   └── CookingPortalRepository.kt
│   ├── backup/                   # Rezept-Export/-Import, Einkaufslisten-Teilen (JSON-DTOs)
│   ├── bluetooth/                # BluetoothTransfer (RFCOMM zwischen gekoppelten Geräten)
│   ├── prefs/                    # Einstellungen (SharedPreferences)
│   └── remote/                   # Portal-Quellen, Parser, OpenFoodFactsApi
├── ui/
│   ├── FoodioApp.kt              # NavHost, Bottom-Bar, app-weiter Barcode-Scan
│   ├── goods/
│   │   ├── GoodsScreen.kt        # Waren-Modul: Tabs Einkauf (Default) + Vorrat
│   │   └── ItemEditScreen.kt     # gemeinsames Bearbeiten-Panel beider Tabs (isPantry)
│   ├── shopping/
│   │   ├── ShoppingListScreen.kt # ShoppingTab (Einkauf-Tab-Inhalt)
│   │   ├── ShoppingUiState.kt
│   │   └── ShoppingViewModel.kt
│   ├── pantry/
│   │   ├── PantryListScreen.kt   # PantryTab (Vorrat-Tab-Inhalt)
│   │   ├── PantryInventoryScreen.kt
│   │   └── PantryViewModel.kt
│   ├── scan/
│   │   └── ScanViewModel.kt      # Barcode-Lookup + Buchen auf Einkauf/Vorrat
│   ├── share/                    # Bluetooth-Sheets (Senden/Empfangen) + ViewModel
│   ├── recipe/                   # Rezeptliste, Detail, Editoren, Übernehmen
│   ├── portal/                   # Kochportal-Suche + Detail
│   ├── settings/                 # Einstellungs-Sheet
│   ├── components/               # wiederverwendbare Bausteine (Scaffold, Felder, Sheets …)
│   ├── common/                   # Formatierung
│   └── theme/
└── util/                         # Bilder, QR-Codes, Drucken
```
