# Architektur

Klassisches MVVM mit Repository-Schicht:

```
UI (Compose)  →  ViewModel  →  Repository  →  ObjectBox (Box<T>)
   ^                                              |
   |________________ StateFlow / Flow ____________|
```

- **UI (Compose):** Zeigt Zustand an, leitet Nutzeraktionen an das ViewModel.
  Enthält keine Geschäftslogik.
- **ViewModel:** Hält den UI-Zustand als `StateFlow`, ruft das Repository auf.
- **Repository:** Einzige Schicht, die ObjectBox kennt. Kapselt CRUD, Queries
  und Backup/Import. Gibt Domain-Objekte bzw. Flows zurück.
- **ObjectBox:** Persistenz. Wird nie direkt aus UI oder ViewModel angesprochen.

Regel: **Nur das Repository importiert ObjectBox-Typen.** So bleibt die
Datenbank austauschbar.
