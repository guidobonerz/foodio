package de.drazil.foodio.data.repository

import io.objectbox.query.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/**
 * Brückt ObjectBox-Reaktivität auf einen Kotlin-[Flow]. Bewusst über
 * [callbackFlow] statt der optionalen ObjectBox-Flow-Extension, damit es
 * unabhängig von der Bibliotheksversion funktioniert. Wird von allen
 * Repositories im Paket geteilt.
 *
 * [subscribe] liefert den Anfangsbestand von sich aus (auf einem
 * ObjectBox-Hintergrund-Thread) – kein eigenes `find()` nötig, das sonst auf
 * dem Thread des Collectors (typisch: Main) laufen würde. [conflate], weil die
 * UI nur den jeweils letzten Stand braucht.
 */
internal fun <T> Query<T>.asFlow(): Flow<List<T>> = callbackFlow {
    val subscription = subscribe().observer { data -> trySend(data) }
    awaitClose { subscription.cancel() }
}.conflate()
