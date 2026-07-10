package de.drazil.foodio.ui.portal

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import de.drazil.foodio.R
import de.drazil.foodio.data.prefs.PortalFilterStore
import de.drazil.foodio.data.remote.Difficulty
import de.drazil.foodio.data.remote.Diet
import de.drazil.foodio.data.remote.Nutrition
import de.drazil.foodio.data.remote.MaxTime
import de.drazil.foodio.data.remote.MinRating
import de.drazil.foodio.data.remote.RecipeFilters
import de.drazil.foodio.data.repository.CookingPortalRepository
import de.drazil.foodio.di.ServiceLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

/**
 * Hält den Zustand des Kochportals (Quellenauswahl, Filter, Suche, Detail) und
 * delegiert an das [CookingPortalRepository]. [AndroidViewModel], weil der
 * Import das Rezeptbild über den Application-Context speichert. Enthält keine
 * Netzwerk-/ObjectBox-Typen.
 */
class PortalViewModel(
    app: Application,
    private val repo: CookingPortalRepository,
    private val filterStore: PortalFilterStore = PortalFilterStore(app),
) : AndroidViewModel(app) {

    private val _search = MutableStateFlow(defaultState())
    val search: StateFlow<PortalUiState> = _search.asStateFlow()

    private val _detail = MutableStateFlow(PortalDetailState())
    val detail: StateFlow<PortalDetailState> = _detail.asStateFlow()

    /** true, sobald der Nutzer selbst Filter geändert hat – dann darf das
     *  asynchron nachgeladene, gespeicherte Ergebnis nichts mehr überschreiben. */
    private var userTouchedFilters = false

    init {
        // Gespeicherte Filter asynchron nachladen: Der erste SharedPreferences-
        // Zugriff liest die XML-Datei synchron von der Platte und würde sonst
        // beim ersten Wechsel ins Portal-Modul den Main-Thread blockieren.
        viewModelScope.launch(Dispatchers.IO) {
            val saved = savedState()
            _search.update { state -> if (userTouchedFilters) state else saved }
        }
    }

    /** Startzustand ohne Platten-Zugriff: alle aktivierten Quellen, keine Filter. */
    private fun defaultState(): PortalUiState {
        val sources = repo.availableSources()
        return PortalUiState(
            sources = sources,
            selectedSources = sources.filter { it.enabled }.map { it.id }.toSet(),
        )
    }

    private fun savedState(): PortalUiState {
        val default = defaultState()
        // Gespeicherte Auswahl auf noch existierende, aktivierte Quellen begrenzen
        // (falls eine Quelle entfernt/deaktiviert wurde). Fällt sie dadurch leer,
        // greift wieder der Standard – so bleibt die Suche immer bedienbar.
        val savedSelected = filterStore.loadSelectedSources()
            ?.filterTo(mutableSetOf()) { id -> default.sources.any { it.id == id && it.enabled } }
        return default.copy(
            selectedSources = savedSelected?.takeIf { it.isNotEmpty() } ?: default.selectedSources,
            diet = filterStore.loadDiet(),
            minRating = filterStore.loadMinRating(),
            maxTime = filterStore.loadMaxTime(),
            difficulty = filterStore.loadDifficulty(),
            nutrition = filterStore.loadNutrition(),
        )
    }

    fun onQueryChange(query: String) = _search.update { it.copy(query = query) }

    /** Aktivierte Quelle an-/abwählen. Deaktivierte Quellen werden ignoriert. */
    fun toggleSource(id: String) = updateAndPersist { state ->
        val source = state.sources.firstOrNull { it.id == id }
        if (source == null || !source.enabled) return@updateAndPersist state
        val selected = state.selectedSources.toMutableSet()
        if (!selected.add(id)) selected.remove(id)
        state.copy(selectedSources = selected)
    }

    fun setDiet(diet: Diet) = updateAndPersist { it.copy(diet = diet) }

    fun setMinRating(minRating: MinRating) = updateAndPersist { it.copy(minRating = minRating) }

    fun setMaxTime(maxTime: MaxTime) = updateAndPersist { it.copy(maxTime = maxTime) }

    fun setDifficulty(difficulty: Difficulty) = updateAndPersist { it.copy(difficulty = difficulty) }

    fun setNutrition(nutrition: Nutrition) = updateAndPersist { it.copy(nutrition = nutrition) }

    /** Setzt alle Filter (inkl. Quellenauswahl) auf den Standard zurück. */
    fun resetFilters() = updateAndPersist { state ->
        state.copy(
            diet = Diet.ANY,
            minRating = MinRating.ANY,
            maxTime = MaxTime.ANY,
            difficulty = Difficulty.ANY,
            nutrition = Nutrition.ANY,
            selectedSources = state.sources.filter { it.enabled }.map { it.id }.toSet(),
        )
    }

    /**
     * Wendet [transform] auf den Zustand an und persistiert die daraus
     * resultierende Filter-Auswahl, damit sie den nächsten App-Start übersteht.
     */
    private fun updateAndPersist(transform: (PortalUiState) -> PortalUiState) {
        userTouchedFilters = true
        val state = _search.updateAndGet(transform)
        viewModelScope.launch(Dispatchers.IO) {
            filterStore.save(
                selectedSources = state.selectedSources,
                diet = state.diet,
                minRating = state.minRating,
                maxTime = state.maxTime,
                difficulty = state.difficulty,
                nutrition = state.nutrition,
            )
        }
    }

    /** Startet die Suche zur aktuellen Eingabe über die ausgewählten Quellen. */
    fun search() {
        val state = _search.value
        val query = state.query.trim()
        if (query.isEmpty() || state.selectedSources.isEmpty()) return
        _search.update { it.copy(loading = true, error = null, searched = true) }
        val filters = RecipeFilters(
            diet = state.diet,
            minRating = state.minRating,
            maxTime = state.maxTime,
            difficulty = state.difficulty,
            nutrition = state.nutrition,
        )
        viewModelScope.launch {
            runCatching { repo.search(query, state.selectedSources, filters) }
                .onSuccess { outcome ->
                    _search.update {
                        it.copy(loading = false, results = outcome.items, failedSources = outcome.failedSources)
                    }
                }
                .onFailure {
                    _search.update {
                        it.copy(loading = false, results = emptyList(), error = networkError())
                    }
                }
        }
    }

    /** Lädt die Detail-Vorschau für [id] aus der Quelle [sourceId]. */
    fun loadDetail(sourceId: String, id: String) {
        _detail.value = PortalDetailState(loading = true)
        viewModelScope.launch {
            runCatching { repo.loadDetail(sourceId, id) }
                .onSuccess { recipe -> _detail.value = PortalDetailState(recipe = recipe, loading = false) }
                .onFailure { _detail.value = PortalDetailState(loading = false, error = networkError()) }
        }
    }

    /**
     * Importiert das aktuell geladene Rezept und ruft [onDone] mit der neuen
     * lokalen Rezept-ID auf (für die Navigation ins Rezept-Modul).
     */
    fun import(onDone: (Long) -> Unit) {
        val recipe = _detail.value.recipe ?: return
        _detail.update { it.copy(importing = true, error = null) }
        viewModelScope.launch {
            runCatching { repo.import(getApplication(), recipe) }
                .onSuccess { newId ->
                    _detail.update { it.copy(importing = false) }
                    onDone(newId)
                }
                .onFailure {
                    _detail.update { it.copy(importing = false, error = networkError()) }
                }
        }
    }

    private fun networkError(): String =
        getApplication<Application>().getString(R.string.portal_error_network)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as Application
                PortalViewModel(app, ServiceLocator.cookingPortalRepository)
            }
        }
    }
}
