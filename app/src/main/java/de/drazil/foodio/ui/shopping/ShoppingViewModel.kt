package de.drazil.foodio.ui.shopping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.drazil.foodio.data.backup.ImportResult
import de.drazil.foodio.data.backup.ShoppingShareManager
import de.drazil.foodio.data.model.IngredientCondition
import de.drazil.foodio.data.model.Shop
import de.drazil.foodio.data.model.ShoppingItem
import de.drazil.foodio.data.repository.ItemCatalogRepository
import de.drazil.foodio.data.repository.PantryRepository
import de.drazil.foodio.data.repository.ShoppingRepository
import de.drazil.foodio.di.ServiceLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Hält den UI-Zustand der Einkaufsliste als [StateFlow] und delegiert alle
 * Datenoperationen an das Repository. Enthält keine ObjectBox-Typen.
 */
class ShoppingViewModel(
    private val repo: ShoppingRepository,
    private val pantryRepo: PantryRepository,
    catalog: ItemCatalogRepository,
    private val shareManager: ShoppingShareManager,
) : ViewModel() {

    val uiState: StateFlow<ShoppingUiState> =
        combine(repo.observeItems(), repo.observeShops()) { items, shops ->
            // Dank flowOn(Default) läuft das Mapping (inkl. der DB-Auflösung
            // der Shop-Relation in toRowUi) nicht auf dem Main-Thread.
            val rows = items.map { it.toRowUi() }
            val open = rows.filterNot { it.isDone }
            ShoppingUiState(
                openItems = open,
                openGroups = open.toShopGroups(),
                doneItems = rows.filter { it.isDone },
                shops = shops,
                loading = false,
            )
        }.flowOn(Dispatchers.Default).stateIn(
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

    fun toggleDone(row: ShoppingRowUi) = viewModelScope.launch(Dispatchers.IO) {
        val nowDone = !row.isDone
        repo.setDone(row.id, nowDone)
        // Abhaken = gekauft: Die Menge wandert in passende Vorrat-Einträge;
        // fehlt der Artikel dort noch, wird er neu in den Vorrat übernommen.
        // Beim Zurücknehmen wird die Menge wieder abgezogen (Umschalten bleibt
        // dadurch verlustfrei).
        val item = repo.getItem(row.id) ?: return@launch
        pantryRepo.adjustQuantity(
            name = item.name,
            quantity = item.quantity,
            unit = item.measurementUnit,
            add = nowDone,
            conditions = item.conditions,
            // Shop des Artikels wandert mit in den Vorrat (Nachkauf-Hinweis).
            shopId = item.shopTarget?.id,
            // Ebenso der Gebinde-Inhalt (z. B. 0,75 Liter je Flasche).
            contentQuantity = item.contentQuantity,
            contentUnit = item.contentUnit,
            // Und die Non-Food-Einordnung (für neu angelegte Vorrat-Einträge).
            isNonFood = item.isNonFood,
        )
    }

    fun deleteItem(itemId: Long) = viewModelScope.launch(Dispatchers.IO) {
        repo.deleteItem(itemId)
    }

    /** Speichert die per Drag-and-drop festgelegte Reihenfolge eines Abschnitts. */
    fun saveSortOrder(orderedIds: List<Long>) = viewModelScope.launch(Dispatchers.IO) {
        repo.updateSortOrder(orderedIds)
    }

    fun clearDone() = viewModelScope.launch(Dispatchers.IO) {
        repo.clearDone()
    }

    /**
     * Legt einen Artikel an (id == 0) oder aktualisiert ihn. [contentQuantity]/
     * [contentUnitName] beschreiben den Inhalt eines Gebindes (z. B. 0,75 Liter
     * je Flasche) und sind null, wenn die Einheit selbst eine Maßeinheit ist.
     * Die eigentliche Persistenz läuft im IO-Dispatcher.
     */
    fun saveItem(
        id: Long,
        name: String,
        quantity: Double,
        unitName: String,
        shopId: Long?,
        conditions: Set<IngredientCondition>,
        contentQuantity: Double? = null,
        contentUnitName: String? = null,
        isNonFood: Boolean = false,
    ) = viewModelScope.launch(Dispatchers.IO) {
        val existing = if (id != 0L) repo.getItem(id) else null
        val item = (existing ?: ShoppingItem()).apply {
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
    }

    suspend fun loadItem(id: Long): ShoppingItem? =
        withContext(Dispatchers.IO) { repo.getItem(id) }

    /** Kompaktes JSON der offenen Artikel (für die QR-Übertragung) oder null bei leerer Liste. */
    suspend fun exportShareJson(): String? =
        withContext(Dispatchers.IO) { shareManager.export() }

    /** Hängt geteilte Artikel (z. B. aus einem QR-Code) an die Liste an; wirft bei ungültigem Inhalt. */
    suspend fun importShareJson(content: String): ImportResult =
        withContext(Dispatchers.IO) { shareManager.import(content) }

    fun addShop(name: String) = viewModelScope.launch(Dispatchers.IO) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) repo.upsertShop(Shop(name = trimmed))
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ShoppingViewModel(
                    ServiceLocator.shoppingRepository,
                    ServiceLocator.pantryRepository,
                    ServiceLocator.itemCatalogRepository,
                    ServiceLocator.shoppingShareManager,
                )
            }
        }
    }
}
