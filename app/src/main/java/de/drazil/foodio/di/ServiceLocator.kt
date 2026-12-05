package de.drazil.foodio.di

import android.content.Context
import de.drazil.foodio.data.ObjectBox
import de.drazil.foodio.data.backup.RecipeBackupManager
import de.drazil.foodio.data.backup.ShoppingShareManager
import de.drazil.foodio.data.bluetooth.BluetoothTransfer
import de.drazil.foodio.data.prefs.SettingsStore
import de.drazil.foodio.data.remote.AppUpdateChecker
import de.drazil.foodio.data.remote.BellaCucinaSource
import de.drazil.foodio.data.remote.ChefkochSource
import de.drazil.foodio.data.remote.DasKochrezeptSource
import de.drazil.foodio.data.remote.EssenUndTrinkenSource
import de.drazil.foodio.data.remote.KochbarSource
import de.drazil.foodio.data.remote.KuechengoetterSource
import de.drazil.foodio.data.remote.MarcelPaaSource
import de.drazil.foodio.data.remote.RezeptweltSource
import de.drazil.foodio.data.repository.CookingPortalRepository
import de.drazil.foodio.data.repository.ItemCatalogRepository
import de.drazil.foodio.data.repository.PantryRepository
import de.drazil.foodio.data.repository.PantryRestockCoordinator
import de.drazil.foodio.data.repository.RecipeRepository
import de.drazil.foodio.data.repository.ShoppingRepository

/**
 * Minimaler manueller DI-Container. Hilt ist laut docs/tech-stack.md optional;
 * für die erste Ausbaustufe genügt dieser ServiceLocator. Bei wachsender
 * Komplexität kann hier auf Hilt umgestellt werden, ohne die Aufrufer zu ändern.
 */
object ServiceLocator {

    private lateinit var appContext: Context

    /** Einmalig aus der Application-Klasse aufrufen (analog ObjectBox.init). */
    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val settingsStore: SettingsStore by lazy {
        SettingsStore(appContext)
    }

    val appUpdateChecker: AppUpdateChecker by lazy {
        AppUpdateChecker(appContext)
    }

    val shoppingRepository: ShoppingRepository by lazy {
        ShoppingRepository(ObjectBox.store)
    }

    val recipeRepository: RecipeRepository by lazy {
        RecipeRepository(ObjectBox.store)
    }

    val recipeBackupManager: RecipeBackupManager by lazy {
        RecipeBackupManager(recipeRepository)
    }

    val shoppingShareManager: ShoppingShareManager by lazy {
        ShoppingShareManager(shoppingRepository)
    }

    val bluetoothTransfer: BluetoothTransfer by lazy {
        BluetoothTransfer(appContext)
    }

    val pantryRepository: PantryRepository by lazy {
        PantryRepository(ObjectBox.store)
    }

    val itemCatalogRepository: ItemCatalogRepository by lazy {
        ItemCatalogRepository(ObjectBox.store)
    }

    val pantryRestockCoordinator: PantryRestockCoordinator by lazy {
        PantryRestockCoordinator(settingsStore, pantryRepository, shoppingRepository)
    }

    val cookingPortalRepository: CookingPortalRepository by lazy {
        CookingPortalRepository(
            sources = listOf(
                ChefkochSource(),
                BellaCucinaSource(),
                KochbarSource(),
                DasKochrezeptSource(),
                EssenUndTrinkenSource(),
                MarcelPaaSource(),
                KuechengoetterSource(),
                RezeptweltSource(),
            ),
            recipeRepository = recipeRepository,
        )
    }
}
