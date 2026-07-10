package de.drazil.foodio

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import de.drazil.foodio.data.prefs.DisplayKeepAwake
import de.drazil.foodio.data.prefs.SettingsStore
import de.drazil.foodio.ui.FoodioApp
import de.drazil.foodio.ui.theme.FoodioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

/**
 * Einstiegs-Activity. Hostet die gesamte Compose-UI (Navigation + Bottom-Bar).
 * Android 16 erzwingt Edge-to-Edge (siehe docs/tech-stack.md); das Scaffold der
 * Screens verarbeitet die System-Insets.
 */
class MainActivity : ComponentActivity() {

    /** Zählt Nutzereingaben – jede Eingabe startet den Display-Timeout neu. */
    private val interactionTick = MutableStateFlow(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        keepScreenOnPerSetting()
        setContent {
            FoodioTheme {
                FoodioApp()
            }
        }
    }

    /** Meldet jede Eingabe (Touch, Taste) an den Timeout-Sammler. */
    override fun onUserInteraction() {
        super.onUserInteraction()
        interactionTick.value++
    }

    /**
     * Hält das Display gemäß der Einstellung „Display anlassen" wach (z. B. beim
     * Einkaufen oder Kochen). `FLAG_KEEP_SCREEN_ON` gilt nur für dieses Fenster –
     * kein Wakelock, keine Permission. `collectLatest` bricht den laufenden
     * Timer bei jeder Eingabe bzw. Einstellungsänderung ab und startet ihn neu;
     * `repeatOnLifecycle` stoppt die Auswertung im Hintergrund und beginnt beim
     * Zurückkehren in die App mit frischem Timeout.
     */
    private fun keepScreenOnPerSetting() {
        val settings = SettingsStore(this)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                settings.observeDisplayKeepAwake()
                    .flowOn(Dispatchers.IO)
                    .combine(interactionTick) { setting, _ -> setting }
                    .collectLatest { setting ->
                        when (setting) {
                            DisplayKeepAwake.SYSTEM -> keepScreenOn(false)
                            DisplayKeepAwake.ALWAYS -> keepScreenOn(true)
                            else -> {
                                val minutes = setting.timeoutMinutes ?: return@collectLatest
                                keepScreenOn(true)
                                delay(minutes * 60_000L)
                                keepScreenOn(false)
                            }
                        }
                    }
            }
        }
    }

    private fun keepScreenOn(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
