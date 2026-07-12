package de.drazil.foodio

import android.app.Application
import de.drazil.foodio.data.ObjectBox
import de.drazil.foodio.di.ServiceLocator

/**
 * Application-Einstiegspunkt. Initialisiert ObjectBox und den ServiceLocator
 * genau einmal beim App-Start. Registriert in der AndroidManifest.xml via
 * android:name.
 */
class FoodioApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ObjectBox.init(this)
        ServiceLocator.init(this)
    }
}
