package de.drazil.foodio.data.remote

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Zustand der Update-Prüfung (App-Start und „Über Foodio"-Dialog). */
sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data object UpToDate : UpdateCheckState
    data class UpdateAvailable(val version: String, val url: String) : UpdateCheckState
    data object Failed : UpdateCheckState
}

/**
 * Vergleicht die installierte Version (versionName aus dem PackageManager) mit
 * dem jüngsten GitHub-Release ([AppUpdateApi]). Lebt als Singleton im
 * ServiceLocator, damit App-Start-Prüfung und „Über Foodio"-Dialog denselben
 * Zustand teilen und nicht doppelt prüfen.
 */
class AppUpdateChecker(
    private val context: Context,
    private val api: AppUpdateApi = AppUpdateApi(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {

    private val _state = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val state: StateFlow<UpdateCheckState> = _state.asStateFlow()

    /** Startet die Prüfung; eine bereits laufende wird nicht erneut gestartet. */
    fun check() {
        if (_state.value == UpdateCheckState.Checking) return
        _state.value = UpdateCheckState.Checking
        scope.launch {
            val current = runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }.getOrNull().orEmpty()
            _state.value = runCatching { api.fetchLatest() }.fold(
                onSuccess = { latest ->
                    if (latest != null && AppUpdateApi.isNewer(latest.version, current)) {
                        UpdateCheckState.UpdateAvailable(
                            version = latest.version,
                            url = latest.apkUrl ?: latest.htmlUrl,
                        )
                    } else {
                        UpdateCheckState.UpToDate
                    }
                },
                onFailure = { UpdateCheckState.Failed },
            )
        }
    }
}
