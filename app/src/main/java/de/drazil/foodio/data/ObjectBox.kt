package de.drazil.foodio.data

import android.content.Context
import io.objectbox.BoxStore
import de.drazil.foodio.data.model.MyObjectBox

/**
 * Zentrale Bereitstellung des [BoxStore]. Einmalig in der Application-Klasse
 * initialisiert (siehe FoodioApp). Nur das Repository greift über diesen
 * Store auf ObjectBox zu – siehe docs/architecture.md.
 *
 * Hinweis: Die Klasse [MyObjectBox] wird von ObjectBox beim Build aus den
 * mit @Entity annotierten Modellklassen generiert. Falls die IDE sie rot
 * markiert: einmal Gradle-Sync + Build ausführen.
 */
object ObjectBox {

    lateinit var store: BoxStore
        private set

    fun init(context: Context) {
        if (::store.isInitialized) return
        store = MyObjectBox.builder()
            .androidContext(context.applicationContext)
            .build()
    }
}
