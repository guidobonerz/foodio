package de.drazil.foodio.ui.shopping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.drazil.foodio.data.model.IngredientCondition
import de.drazil.foodio.data.model.Shop
import de.drazil.foodio.data.model.ShoppingItem
import de.drazil.foodio.data.repository.ItemCatalogRepository
import de.drazil.foodio.data.repository.ShoppingRepository
import de.drazil.foodio.di.ServiceLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Hält den UI-Zustand der Einkaufsliste als [StateFlow] und delegiert alle
 * Datenoperationen an das Repository. Enthält keine ObjectBox-Typen.
 */
class ShoppingViewModel(
    private val repo: ShoppingRepository,
    catalog: ItemCatalogRepository
) : ViewModel() {

    val uiState: StateFlow<ShoppingUiState> =
        combine(repo.observeItems(), repo.observeShops()) { items, shops ->
            ShoppingUiState(items = items, shops = shops, loading = false)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ShoppingUiState()
        )

    /** Zentrale Namensvorschläge (alle Listen) für die Auto-Vervollständigung. */
    val nameSuggestions: StateFlow<List<String>> =
        catalog.observeNames().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    // --- Aktionen ------------------------------------------------------------

    fun toggleDone(item: ShoppingItem) = viewModelScope.launch(Dispatchers.IO) {
        repo.setDone(item.id, !item.isDone)
    }

    fun deleteItem(itemId: Long) = viewModelScope.launch(Dispatchers.IO) {
        repo.deleteItem(itemId)
    }

    fun clearDone() = viewModelScope.launch(Dispatchers.IO) {
        repo.clearDone()
    }

    /**
     * Legt einen Artikel an (id == 0) oder aktualisiert ihn. Die eigentliche
     * Persistenz läuft im IO-Dispatcher.
     */
    fun saveItem(
        id: Long,
        name: String,
        quantity: Double,
        unitName: String,
        shopId: Long?,
        conditions: Set<IngredientCondition>
    ) = viewModelScope.launch(Dispatchers.IO) {
        val existing = if (id != 0L) repo.getItem(id) else null
        val item = (existing ?: ShoppingItem()).apply {
            this.id = id
            this.name = name.trim()
            this.quantity = quantity
            this.unit = unitName
            this.conditions = IngredientCondition.serialize(conditions)
        }
        repo.upsertItem(item, shopId)
    }

    suspend fun loadItem(id: Long): ShoppingItem? =
        withContext(Dispatchers.IO) { repo.getItem(id) }

    fun addShop(name: String) = viewModelScope.launch(Dispatchers.IO) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) repo.upsertShop(Shop(name = trimmed))
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ShoppingViewModel(
                    ServiceLocator.shoppingRepository,
                    ServiceLocator.itemCatalogRepository
                )
            }
        }
    }
}
