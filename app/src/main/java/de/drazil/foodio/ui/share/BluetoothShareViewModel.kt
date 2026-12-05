package de.drazil.foodio.ui.share

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.drazil.foodio.data.backup.ImportResult
import de.drazil.foodio.data.backup.RecipeBackupManager
import de.drazil.foodio.data.backup.ShoppingShareManager
import de.drazil.foodio.data.bluetooth.BluetoothPeer
import de.drazil.foodio.data.bluetooth.BluetoothTransfer
import de.drazil.foodio.data.bluetooth.InvalidTransferException
import de.drazil.foodio.data.bluetooth.PeerUnreachableException
import de.drazil.foodio.di.ServiceLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Was per Bluetooth gesendet werden soll. */
sealed interface ShareContent {
    data class Recipe(val id: Long, val title: String) : ShareContent
    data object ShoppingList : ShareContent
}

/**
 * Warum eine Übertragung scheiterte: nichts zu senden, Zielgerät nicht
 * erreichbar (lauscht nicht / außer Reichweite), Verbindung mittendrin
 * abgebrochen oder unlesbare Daten.
 */
enum class ShareError { NOTHING_TO_SEND, UNREACHABLE, CONNECTION, INVALID_DATA }

sealed interface BluetoothShareState {
    data object Idle : BluetoothShareState
    data class Sending(val deviceName: String) : BluetoothShareState
    data object Sent : BluetoothShareState
    data object Receiving : BluetoothShareState

    /** Empfangen und importiert: Ergebnis getrennt nach Rezepten und Artikeln. */
    data class Received(val recipes: ImportResult, val items: ImportResult) : BluetoothShareState
    data class Failed(val error: ShareError) : BluetoothShareState
}

/**
 * Steuert das Teilen per Bluetooth: Rezept bzw. Einkaufsliste senden und
 * Empfangenes importieren (Merge, Duplikate werden übersprungen). Die
 * Funkstrecke kapselt [BluetoothTransfer], die Formate die Backup-Manager.
 */
class BluetoothShareViewModel(
    private val transfer: BluetoothTransfer,
    private val recipeBackup: RecipeBackupManager,
    private val shoppingShare: ShoppingShareManager,
) : ViewModel() {

    private val _state = MutableStateFlow<BluetoothShareState>(BluetoothShareState.Idle)
    val state: StateFlow<BluetoothShareState> = _state

    private var job: Job? = null

    val isSupported: Boolean get() = transfer.isSupported
    val isEnabled: Boolean get() = transfer.isEnabled
    fun hasPermission(): Boolean = transfer.hasPermission()
    fun pairedDevices(): List<BluetoothPeer> = transfer.pairedDevices()

    fun send(content: ShareContent, peer: BluetoothPeer) {
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = BluetoothShareState.Sending(peer.name)
            val payload = withContext(Dispatchers.IO) {
                when (content) {
                    is ShareContent.Recipe -> recipeBackup.exportRecipe(content.id, System.currentTimeMillis())
                    ShareContent.ShoppingList -> shoppingShare.export()
                }
            }
            if (payload == null) {
                _state.value = BluetoothShareState.Failed(ShareError.NOTHING_TO_SEND)
                return@launch
            }
            _state.value = try {
                transfer.send(peer.address, payload)
                BluetoothShareState.Sent
            } catch (e: Exception) {
                // Beim Abbruch (Sheet geschlossen) keinen Fehler melden.
                ensureActive()
                Log.w(TAG, "Bluetooth send failed", e)
                BluetoothShareState.Failed(
                    if (e is PeerUnreachableException) ShareError.UNREACHABLE else ShareError.CONNECTION,
                )
            }
        }
    }

    /** Lauscht auf eine eingehende Übertragung und importiert sie. */
    fun receive() {
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = BluetoothShareState.Receiving
            val content = try {
                transfer.receive()
            } catch (e: Exception) {
                ensureActive()
                Log.w(TAG, "Bluetooth receive failed", e)
                _state.value = BluetoothShareState.Failed(
                    if (e is InvalidTransferException) ShareError.INVALID_DATA else ShareError.CONNECTION,
                )
                return@launch
            }
            _state.value = try {
                withContext(Dispatchers.IO) {
                    BluetoothShareState.Received(
                        recipes = recipeBackup.import(content),
                        items = shoppingShare.import(content),
                    )
                }
            } catch (e: Exception) {
                ensureActive()
                Log.w(TAG, "Bluetooth import failed", e)
                BluetoothShareState.Failed(ShareError.INVALID_DATA)
            }
        }
    }

    /** Bricht eine laufende Übertragung ab und setzt den Zustand zurück. */
    fun reset() {
        job?.cancel()
        job = null
        _state.value = BluetoothShareState.Idle
    }

    companion object {
        private const val TAG = "BluetoothShare"

        val Factory = viewModelFactory {
            initializer {
                BluetoothShareViewModel(
                    ServiceLocator.bluetoothTransfer,
                    ServiceLocator.recipeBackupManager,
                    ServiceLocator.shoppingShareManager,
                )
            }
        }
    }
}
