# Build- & Run-Befehle

```bash
./gradlew assembleDebug      # Debug-APK bauen
./gradlew installDebug       # auf verbundenem Gerät/Emulator installieren
./gradlew test               # Unit-Tests
./gradlew connectedCheck     # Instrumentierte Tests (Gerät/Emulator nötig)
./gradlew lint               # Lint-Prüfung
```

ObjectBox benötigt das Gradle-Plugin und den Annotation-Processor (KSP). Beim
Hinzufügen der Abhängigkeiten die jeweils aktuelle Version aus der offiziellen
ObjectBox-Doku verwenden.

SDK-Konfiguration in `build.gradle.kts` (Modul `app`):

```kotlin
android {
    compileSdk = 36
    defaultConfig {
        minSdk = 36        // nur Android 16+
        targetSdk = 36
    }
}
```
