plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.objectbox)
}

android {
    namespace = "de.drazil.foodio"
    compileSdk = 36

    defaultConfig {
        applicationId = "de.drazil.foodio"
        minSdk = 36        // nur Android 16+ (siehe docs/tech-stack.md)
        targetSdk = 36
        // Beim Tag-Build in GitHub Actions (v2.0.8 → 2.0.8) folgt die Version
        // dem Git-Tag; lokale Builds nutzen den Fallback. Angezeigt wird sie
        // im „Über Foodio"-Dialog des Einstellungs-Sheets.
        val tagVersion = System.getenv("GITHUB_REF_NAME")
            ?.takeIf { System.getenv("GITHUB_REF_TYPE") == "tag" }
            ?.removePrefix("v")
        versionName = tagVersion ?: "0.1.0"
        // Der versionCode muss pro Release steigen, sonst verweigert Android
        // die Installation über eine bestehende Version. Aus dem Tag abgeleitet:
        // major*10000 + minor*100 + patch (v2.0.8 → 20008). Lokale Builds
        // bleiben bei 1 – vor dem Installieren über ein Release deinstallieren.
        versionCode = tagVersion
            ?.split('.')
            ?.map { part -> part.takeWhile(Char::isDigit) }
            ?.takeIf { parts -> parts.isNotEmpty() && parts.all { it.isNotEmpty() } }
            ?.let { parts ->
                parts.getOrElse(0) { "0" }.toInt() * 10_000 +
                    parts.getOrElse(1) { "0" }.toInt() * 100 +
                    parts.getOrElse(2) { "0" }.toInt()
            }
            ?: 1

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Damit AppCompat die getönten Vektor-Icons (z. B. der Zurück-Chevron
        // über app:navigationIconTint / app:srcCompat) zuverlässig rendert.
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // Signatur nur, wenn die Umgebungsvariablen gesetzt sind (CI-Release-Build
    // über GitHub Actions). Lokale Builds bleiben davon unberührt.
    val releaseKeystoreFile = System.getenv("RELEASE_KEYSTORE_FILE")
    if (releaseKeystoreFile != null) {
        signingConfigs {
            create("release") {
                storeFile = file(releaseKeystoreFile)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // Eigene applicationId, damit Debug- und Release-Build (verschieden
            // signiert) parallel auf einem Gerät installierbar sind. Der Code
            // nutzt überall context.packageName, daher unkritisch.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            // R8: kleinerer und schnellerer Code – Performance nur im
            // Release-Build (nicht im Debug-Build) beurteilen.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (releaseKeystoreFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        // Nur die unterstützten App-Sprachen paketieren – so fallen auch die
        // mitgelieferten Bibliothekstexte (Material & Co.) bei einer nicht
        // unterstützten Systemsprache auf Deutsch/Englisch zurück, statt der
        // App-Sprache zu widersprechen.
        localeFilters += listOf("de", "en")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    // Material-Components nur noch für das XML-Basis-Theme der Activity (Theme.Material3.*).
    implementation(libs.material)

    // Kompiliert die von Compose & Co. mitgelieferten Baseline-Profile bei der
    // Installation (AOT statt JIT) – spürbar beim ersten Öffnen jedes Moduls.
    implementation(libs.androidx.profileinstaller)

    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Jetpack Compose (Versionen über die BOM)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.compose)
    implementation(libs.okhttp)
    implementation(libs.richeditor.compose)
    implementation(libs.ksoup.entities)
    implementation(libs.reorderable)
    implementation(libs.zxing.core)
    implementation(libs.zxing.android.embedded)

    implementation(libs.objectbox.kotlin)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
