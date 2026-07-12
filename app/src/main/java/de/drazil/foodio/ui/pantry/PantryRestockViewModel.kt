package de.drazil.foodio.ui.pantry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.drazil.foodio.data.repository.PantryRestockCoordinator
import de.drazil.foodio.data.repository.PantryRestockPrompt
import de.drazil.foodio.di.ServiceLocator
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Schmaler App-Ebene-Adapter für den [PantryRestockCoordinator]: Der
 * Nachfrage-Dialog („Vorrat aufgebraucht – auf die Einkaufsliste?") hängt in
 * der App-Wurzel (ui/FoodioApp.kt), damit er auch nach dem Verlassen des
 * auslösenden Screens (Bearbeiten-Panel, Inventur) noch erscheint.
 */
class PantryRestockViewModel(
    private val coordinator: PantryRestockCoordinator,
) : ViewModel() {

    /** Anstehende Nachfrage; null, wenn kein Dialog offen ist. */
    val pendingPrompt: StateFlow<PantryRestockPrompt?> = coordinator.pendingPrompt

    /** Name jedes Eintrags, der auf die Einkaufsliste kam – für die Snackbar. */
    val addedToShoppingList: SharedFlow<String> = coordinator.addedToShoppingList

    fun confirm() = coordinator.confirmPending()

    fun dismiss() = coordinator.dismissPending()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                PantryRestockViewModel(ServiceLocator.pantryRestockCoordinator)
            }
        }
    }
}
