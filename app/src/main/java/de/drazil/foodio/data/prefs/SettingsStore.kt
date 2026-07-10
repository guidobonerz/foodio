package de.drazil.foodio.data.prefs

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Wie lange das Display ohne Nutzereingabe anbleibt, während die App im
 * Vordergrund ist. [SYSTEM] überlässt das Abschalten vollständig der
 * System-Einstellung, [ALWAYS] hält das Display dauerhaft wach; die
 * Minuten-Werte halten es nach der letzten Eingabe noch [timeoutMinutes]
 * Minuten wach. Ausgewertet wird das in der MainActivity über
 * `FLAG_KEEP_SCREEN_ON` (kein Wakelock, keine Permission).
 */
enum class DisplayKeepAwake(val timeoutMinutes: Int? = null) {
    SYSTEM,
    MIN_1(1),
    MIN_2(2),
    MIN_5(5),
    MIN_10(10),
    ALWAYS;

    companion object {
        /** Bisheriges Verhalten der App: Display bleibt dauerhaft an. */
        val DEFAULT = ALWAYS
    }
}

/**
 * Persistiert die App-Einstellungen (Einstellungs-Modul) via
 * [SharedPreferences] – wie [PortalFilterStore] bewusst ohne ObjectBox, denn es
 * sind reine UI-Präferenzen, keine Domänendaten. Enums werden über ihren `name`
 * gespeichert und tolerant zurückgelesen (fehlt/unbekannt → Default).
 */
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadDisplayKeepAwake(): DisplayKeepAwake {
        val name = prefs.getString(KEY_DISPLAY_KEEP_AWAKE, null) ?: return DisplayKeepAwake.DEFAULT
        return runCatching { DisplayKeepAwake.valueOf(name) }.getOrDefault(DisplayKeepAwake.DEFAULT)
    }

    fun saveDisplayKeepAwake(value: DisplayKeepAwake) {
        prefs.edit().putString(KEY_DISPLAY_KEEP_AWAKE, value.name).apply()
    }

    /**
     * Aktueller Wert plus jede spätere Änderung – so übernimmt die MainActivity
     * eine im Einstellungs-Screen geänderte Auswahl sofort. Mit `flowOn(IO)`
     * sammeln: der erste SharedPreferences-Zugriff liest synchron von der Platte.
     */
    fun observeDisplayKeepAwake(): Flow<DisplayKeepAwake> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_DISPLAY_KEEP_AWAKE) trySend(loadDisplayKeepAwake())
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        send(loadDisplayKeepAwake())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    companion object {
        private const val PREFS = "app_settings"
        private const val KEY_DISPLAY_KEEP_AWAKE = "display_keep_awake"
    }
}
