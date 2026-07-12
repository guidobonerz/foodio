package de.drazil.foodio.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.drazil.foodio.data.prefs.DisplayKeepAwake
import de.drazil.foodio.data.prefs.PantryZeroAction
import de.drazil.foodio.data.prefs.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel des Einstellungs-Moduls: liest die Auswahl reaktiv aus dem
 * [SettingsStore] und schreibt Änderungen zurück. Prefs-Zugriffe laufen auf dem
 * IO-Dispatcher (der erste Zugriff liest die XML-Datei synchron von der Platte).
 */
class SettingsViewModel(
    app: Application,
    private val store: SettingsStore = SettingsStore(app),
) : AndroidViewModel(app) {

    /** Startet mit dem Default und zieht den gespeicherten Wert asynchron nach. */
    val displayKeepAwake: StateFlow<DisplayKeepAwake> =
        store.observeDisplayKeepAwake()
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.Eagerly, DisplayKeepAwake.DEFAULT)

    fun setDisplayKeepAwake(value: DisplayKeepAwake) {
        viewModelScope.launch(Dispatchers.IO) { store.saveDisplayKeepAwake(value) }
    }

    /** Reaktion auf leer gewordene Vorrat-Einträge (siehe [PantryZeroAction]). */
    val pantryZeroAction: StateFlow<PantryZeroAction> =
        store.observePantryZeroAction()
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.Eagerly, PantryZeroAction.DEFAULT)

    fun setPantryZeroAction(value: PantryZeroAction) {
        viewModelScope.launch(Dispatchers.IO) { store.savePantryZeroAction(value) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                SettingsViewModel(this[APPLICATION_KEY] as Application)
            }
        }
    }
}
