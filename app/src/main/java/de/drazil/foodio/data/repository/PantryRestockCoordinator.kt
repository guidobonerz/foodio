package de.drazil.foodio.data.repository

import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.PantryItem
import de.drazil.foodio.data.model.ShoppingItem
import de.drazil.foodio.data.prefs.PantryZeroAction
import de.drazil.foodio.data.prefs.SettingsStore
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Momentaufnahme eines leer gewordenen Vorrat-Eintrags für die Nachfrage bzw.
 * das Anlegen auf der Einkaufsliste. [quantity] ist die **letzte Menge** vor
 * dem Leerwerden – mit ihr landet der Artikel wieder auf der Liste.
 */
data class PantryRestockPrompt(
    val name: String,
    val quantity: Double,
    val unitName: String,
    val conditions: String?,
    val contentQuantity: Double?,
    val contentUnit: String?,
    val shopId: Long?,
    val isNonFood: Boolean,
) {
    /** Einheit für den Dialogtext – das lokalisierte Label löst die UI auf. */
    val measurementUnit: MeasurementUnit
        get() = MeasurementUnit.fromName(unitName)
}

/**
 * Reagiert app-weit darauf, dass die Menge eines Vorrat-Eintrags auf 0 fällt –
 * je nach Einstellung ([PantryZeroAction]): automatisch mit der letzten Menge
 * auf die Einkaufsliste, per Dialog nachfragen oder nichts tun. Lebt als
 * Singleton im ServiceLocator, damit die Nachfrage auch dann ankommt, wenn der
 * auslösende Screen (Bearbeiten-Panel, Inventur) schon verlassen wurde.
 */
class PantryRestockCoordinator(
    private val settings: SettingsStore,
    private val pantryRepository: PantryRepository,
    private val shoppingRepository: ShoppingRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {

    private val _pendingPrompt = MutableStateFlow<PantryRestockPrompt?>(null)

    /** Anstehende Nachfrage ([PantryZeroAction.ASK]); der Dialog hängt app-weit in der UI. */
    val pendingPrompt: StateFlow<PantryRestockPrompt?> = _pendingPrompt.asStateFlow()

    /** Name jedes Eintrags, der (automatisch oder bestätigt) auf die Liste kam – für die Snackbar. */
    private val _addedToShoppingList = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val addedToShoppingList: SharedFlow<String> = _addedToShoppingList

    /** Laufende Prüfungen je Eintrag, damit schnelles Weitertippen keine Nachfrage auslöst. */
    private val pendingChecks = ConcurrentHashMap<Long, Job>()

    /**
     * Melden, dass die Menge des Eintrags [itemId] gerade von [lastQuantity]
     * (> 0) auf 0 gefallen ist. Die Reaktion läuft leicht verzögert und prüft
     * den Bestand erneut – so löst eine Zwischeneingabe wie „0" beim Tippen
     * von „0,5" in der Inventur nichts aus.
     */
    fun onItemDepleted(itemId: Long, lastQuantity: Double) {
        if (lastQuantity <= 0) return
        pendingChecks.remove(itemId)?.cancel()
        pendingChecks[itemId] = scope.launch {
            delay(CONFIRM_DELAY_MS)
            pendingChecks.remove(itemId)
            val item = pantryRepository.getItem(itemId) ?: return@launch
            if (item.quantity > 0) return@launch
            when (settings.loadPantryZeroAction()) {
                PantryZeroAction.NONE -> Unit
                PantryZeroAction.ASK -> _pendingPrompt.value = snapshotOf(item, lastQuantity)
                PantryZeroAction.AUTO_ADD -> addToShoppingList(snapshotOf(item, lastQuantity))
            }
        }
    }

    /** Nachfrage bestätigt: Eintrag mit der letzten Menge auf die Einkaufsliste. */
    fun confirmPending() {
        val prompt = _pendingPrompt.value ?: return
        _pendingPrompt.value = null
        scope.launch { addToShoppingList(prompt) }
    }

    /** Nachfrage verworfen: nichts weiter tun. */
    fun dismissPending() {
        _pendingPrompt.value = null
    }

    private fun addToShoppingList(prompt: PantryRestockPrompt) {
        shoppingRepository.upsertItem(
            ShoppingItem(
                name = prompt.name,
                quantity = prompt.quantity,
                unit = prompt.unitName,
                conditions = prompt.conditions,
                contentQuantity = prompt.contentQuantity,
                contentUnit = prompt.contentUnit,
                isNonFood = prompt.isNonFood,
            ),
            shopId = prompt.shopId,
        )
        _addedToShoppingList.tryEmit(prompt.name)
    }

    private fun snapshotOf(item: PantryItem, lastQuantity: Double) = PantryRestockPrompt(
        name = item.name,
        quantity = lastQuantity,
        unitName = item.unit,
        conditions = item.conditions,
        contentQuantity = item.contentQuantity,
        contentUnit = item.contentUnit,
        shopId = item.shopTarget?.id,
        isNonFood = item.isNonFood,
    )

    companion object {
        private const val CONFIRM_DELAY_MS = 1_500L
    }
}
