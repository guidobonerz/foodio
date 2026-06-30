package de.drazil.foodio.data.repository

import io.objectbox.query.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Brückt ObjectBox-Reaktivität auf einen Kotlin-[Flow]. Bewusst über
 * [callbackFlow] statt der optionalen ObjectBox-Flow-Extension, damit es
 * unabhängig von der Bibliotheksversion funktioniert. Wird von allen
 * Repositories im Paket geteilt.
 */
internal fun <T> Query<T>.asFlow(): Flow<List<T>> = callbackFlow {
    trySend(find())
    val subscription = subscribe().observer { data -> trySend(data) }
    awaitClose { subscription.cancel() }
}
