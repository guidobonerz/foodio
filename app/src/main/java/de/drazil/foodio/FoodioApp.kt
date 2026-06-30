package de.drazil.foodio

import android.app.Application
import de.drazil.foodio.data.ObjectBox

/**
 * Application-Einstiegspunkt. Initialisiert ObjectBox genau einmal beim
 * App-Start. Registriert in der AndroidManifest.xml via android:name.
 */
class FoodioApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ObjectBox.init(this)
    }
}
