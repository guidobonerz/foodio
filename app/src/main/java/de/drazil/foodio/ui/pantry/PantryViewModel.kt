package de.drazil.foodio.ui.pantry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.drazil.foodio.data.model.IngredientCondition
import de.drazil.foodio.data.model.PantryItem
import de.drazil.foodio.data.model.Shop
import de.drazil.foodio.data.model.ShoppingItem
import de.drazil.foodio.data.repository.ItemCatalogRepository
import de.drazil.foodio.data.repository.PantryRepository
import de.drazil.foodio.data.repository.PantryRestockCoordinator
import de.drazil.foodio.data.repository.ShoppingRepository
import de.drazil.foodio.di.ServiceLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Hält den Zustand des Vorrat-Moduls und delegiert an das [PantryRepository]. */
class PantryViewModel(
    private val repo: PantryRepository,
    private val shoppingRepo: ShoppingRepository,
    catalog: ItemCatalogRepository,
    private val restock: PantryRestockCoordinator,
) : ViewModel() {

    val items: StateFlow<List<PantryItem>> =
        repo.observePantry().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    /** Alle Shops (gemeinsamer Stamm mit der Einkaufsliste) für das Shop-Feld. */
    val shops: StateFlow<List<Shop>> =
        shoppingRepo.observeShops().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    /** Zentrale Namensvorschläge (alle Listen) für die Auto-Vervollständigung. */
    val nameSuggestions: StateFlow<List<String>> =
        catalog.observeNames().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    /**
     * Legt einen Eintrag an (id == 0) oder aktualisiert ihn. [contentQuantity]/
     * [contentUnitName] beschreiben den Inhalt eines Gebindes (z. B. 0,75 Liter
     * je Flasche) und sind null, wenn die Einheit selbst eine Maßeinheit ist.
     */
    fun saveItem(
        id: Long,
        name: String,
        quantity: Double,
        unitName: String,
        conditions: Set<IngredientCondition>,
        shopId: Long? = null,
        contentQuantity: Double? = null,
        contentUnitName: String? = null,
        isNonFood: Boolean = false,
    ) = viewModelScope.launch(Dispatchers.IO) {
        val existing = if (id != 0L) repo.getItem(id) else null
        // Vor dem Überschreiben festhalten – die „letzte Menge" wandert beim
        // Leerwerden je nach Einstellung mit auf die Einkaufsliste.
        val previousQuantity = existing?.quantity
        val item = (existing ?: PantryItem()).apply {
            this.id = id
            this.name = name.trim()
            this.quantity = quantity
            this.unit = unitName
            this.conditions = IngredientCondition.serialize(conditions)
            this.contentQuantity = contentQuantity
            this.contentUnit = contentUnitName
            this.isNonFood = isNonFood
        }
        repo.upsertItem(item, shopId)
        if (previousQuantity != null && previousQuantity > 0 && quantity <= 0.0) {
            restock.onItemDepleted(item.id, previousQuantity)
        }
    }

    suspend fun loadItem(id: Long): PantryItem? =
        withContext(Dispatchers.IO) { repo.getItem(id) }

    /** Setzt die Menge eines Eintrags direkt (Inventur); nie unter 0. */
    fun setQuantity(id: Long, quantity: Double) = viewModelScope.launch(Dispatchers.IO) {
        val item = repo.getItem(id) ?: return@launch
        val previousQuantity = item.quantity
        item.quantity = quantity.coerceAtLeast(0.0)
        repo.upsertItem(item)
        if (previousQuantity > 0 && item.quantity <= 0.0) {
            restock.onItemDepleted(id, previousQuantity)
        }
    }

    fun delete(id: Long) = viewModelScope.launch(Dispatchers.IO) {
        repo.deleteItem(id)
    }

    fun addShop(name: String) = viewModelScope.launch(Dispatchers.IO) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) shoppingRepo.upsertShop(Shop(name = trimmed))
    }

    /**
     * Entfernt einen Shop aus dem gemeinsamen Stamm. Zuordnungen auf Vorrat-
     * Einträgen und Einkaufs-Artikeln werden vorher gelöst; die Einträge
     * selbst bleiben erhalten.
     */
    fun deleteShop(shopId: Long) = viewModelScope.launch(Dispatchers.IO) {
        repo.clearShopReferences(shopId)
        shoppingRepo.deleteShop(shopId)
    }

    /**
     * Setzt den Vorrat-Eintrag mit Menge 1 (in seiner Einheit) auf die
     * Einkaufsliste; ein hinterlegter Shop und der Gebinde-Inhalt wandern mit.
     */
    fun addToShoppingList(item: PantryItem) = viewModelScope.launch(Dispatchers.IO) {
        shoppingRepo.upsertItem(
            ShoppingItem(
                name = item.name,
                quantity = 1.0,
                unit = item.unit,
                conditions = item.conditions,
                contentQuantity = item.contentQuantity,
                contentUnit = item.contentUnit,
                isNonFood = item.isNonFood,
            ),
            shopId = item.shopTarget?.id,
        )
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                PantryViewModel(
                    ServiceLocator.pantryRepository,
                    ServiceLocator.shoppingRepository,
                    ServiceLocator.itemCatalogRepository,
                    ServiceLocator.pantryRestockCoordinator,
                )
            }
        }
    }
}
