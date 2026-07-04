package de.drazil.foodio.ui.pantry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.drazil.foodio.data.model.IngredientCondition
import de.drazil.foodio.data.model.PantryItem
import de.drazil.foodio.data.repository.ItemCatalogRepository
import de.drazil.foodio.data.repository.PantryRepository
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
    catalog: ItemCatalogRepository
) : ViewModel() {

    val items: StateFlow<List<PantryItem>> =
        repo.observePantry().stateIn(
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
        contentQuantity: Double? = null,
        contentUnitName: String? = null
    ) = viewModelScope.launch(Dispatchers.IO) {
        val existing = if (id != 0L) repo.getItem(id) else null
        val item = (existing ?: PantryItem()).apply {
            this.id = id
            this.name = name.trim()
            this.quantity = quantity
            this.unit = unitName
            this.conditions = IngredientCondition.serialize(conditions)
            this.contentQuantity = contentQuantity
            this.contentUnit = contentUnitName
        }
        repo.upsertItem(item)
    }

    suspend fun loadItem(id: Long): PantryItem? =
        withContext(Dispatchers.IO) { repo.getItem(id) }

    fun delete(id: Long) = viewModelScope.launch(Dispatchers.IO) {
        repo.deleteItem(id)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                PantryViewModel(
                    ServiceLocator.pantryRepository,
                    ServiceLocator.itemCatalogRepository
                )
            }
        }
    }
}
