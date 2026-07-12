package de.drazil.foodio.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.drazil.foodio.data.remote.AppUpdateChecker
import de.drazil.foodio.data.remote.UpdateCheckState
import de.drazil.foodio.di.ServiceLocator
import kotlinx.coroutines.flow.StateFlow

/**
 * Schmaler Adapter für den [AppUpdateChecker]: genutzt von der App-Wurzel
 * (Prüfung beim App-Start, siehe ui/FoodioApp.kt) und vom „Über Foodio"-Dialog
 * des Einstellungs-Sheets. Beide teilen sich über das Singleton denselben
 * Zustand.
 */
class AppUpdateViewModel(
    private val checker: AppUpdateChecker,
) : ViewModel() {

    val state: StateFlow<UpdateCheckState> = checker.state

    fun check() = checker.check()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                AppUpdateViewModel(ServiceLocator.appUpdateChecker)
            }
        }
    }
}
