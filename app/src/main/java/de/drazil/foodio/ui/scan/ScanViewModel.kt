package de.drazil.foodio.ui.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.ShoppingItem
import de.drazil.foodio.data.remote.OpenFoodFactsApi
import de.drazil.foodio.data.remote.ScannedProduct
import de.drazil.foodio.data.repository.PantryRepository
import de.drazil.foodio.data.repository.ShoppingRepository
import de.drazil.foodio.di.ServiceLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * App-weiter Barcode-Scan (Button in der Bottom-Bar): schlägt den Code bei
 * Open Food Facts nach und verbucht das bestätigte Produkt wahlweise auf der
 * Einkaufsliste oder im Vorrat. Liefert die Datenbank einen Laden mit
 * ([ScannedProduct.primaryStore]), wird er als Shop angelegt und dem Eintrag
 * zugeordnet.
 */
class ScanViewModel(
    private val shoppingRepo: ShoppingRepository,
    private val pantryRepo: PantryRepository,
    private val productApi: OpenFoodFactsApi = OpenFoodFactsApi(),
) : ViewModel() {

    /**
     * Schlägt einen gescannten Strichcode bei Open Food Facts nach. `null`,
     * wenn der Code unbekannt ist; Netz-/Parse-Fehler werfen eine Exception
     * (die UI zeigt dann eine Fehlermeldung).
     */
    suspend fun lookupBarcode(barcode: String): ScannedProduct? =
        productApi.lookup(barcode)

    /** Setzt das bestätigte Scan-Produkt als offenen Artikel auf die Einkaufsliste. */
    fun addToShoppingList(product: ScannedProduct) = viewModelScope.launch(Dispatchers.IO) {
        shoppingRepo.upsertItem(
            ShoppingItem(
                name = product.displayName,
                quantity = product.quantity ?: 1.0,
                unit = (product.unit ?: MeasurementUnit.STUECK).name,
                // Non-Food-Vermutung der Produktdatenbank (Produkttyp/Kategorien).
                isNonFood = product.isLikelyNonFood,
            ),
            shopId = resolveShopId(product),
        )
    }

    /**
     * Verbucht das bestätigte Scan-Produkt auf dem Vorrat: vorhandene Einträge
     * mit gleichem Namen werden um die Gebindegröße aufsummiert (inkl.
     * Einheiten-Umrechnung), sonst wird ein neuer Eintrag angelegt. Ohne
     * parsebare Gebindegröße zählt der Scan als 1 Stück.
     */
    fun addToPantry(product: ScannedProduct) = viewModelScope.launch(Dispatchers.IO) {
        pantryRepo.adjustQuantity(
            name = product.displayName,
            quantity = product.quantity ?: 1.0,
            unit = product.unit ?: MeasurementUnit.STUECK,
            add = true,
            shopId = resolveShopId(product),
            // Non-Food-Vermutung der Produktdatenbank (Produkttyp/Kategorien).
            isNonFood = product.isLikelyNonFood,
        )
    }

    private fun resolveShopId(product: ScannedProduct): Long? =
        product.primaryStore?.let { shoppingRepo.findOrCreateShop(it) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ScanViewModel(
                    ServiceLocator.shoppingRepository,
                    ServiceLocator.pantryRepository,
                )
            }
        }
    }
}
