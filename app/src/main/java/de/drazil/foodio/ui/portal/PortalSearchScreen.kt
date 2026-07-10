package de.drazil.foodio.ui.portal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import de.drazil.foodio.R
import de.drazil.foodio.data.remote.BellaCucinaSource
import de.drazil.foodio.data.remote.ChefkochSource
import de.drazil.foodio.data.remote.DasKochrezeptSource
import de.drazil.foodio.data.remote.Difficulty
import de.drazil.foodio.data.remote.Diet
import de.drazil.foodio.data.remote.EssenUndTrinkenSource
import de.drazil.foodio.data.remote.KochbarSource
import de.drazil.foodio.data.remote.KuechengoetterSource
import de.drazil.foodio.data.remote.MarcelPaaSource
import de.drazil.foodio.data.remote.MaxTime
import de.drazil.foodio.data.remote.MinRating
import de.drazil.foodio.data.remote.Nutrition
import de.drazil.foodio.data.remote.PortalSearchItem
import de.drazil.foodio.data.remote.RezeptweltSource
import de.drazil.foodio.data.remote.SourceInfo
import de.drazil.foodio.ui.components.EmptyState
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.FoodioTextField
import de.drazil.foodio.ui.components.SettingsMenuAction
import de.drazil.foodio.ui.theme.BrandBlue
import de.drazil.foodio.ui.theme.BrandOrange
import de.drazil.foodio.ui.theme.Dimens

/** Kochportal: Rezepte über mehrere Portale suchen, filtern und zur Vorschau öffnen. */
@Composable
fun PortalSearchScreen(
    onOpenRecipe: (sourceId: String, id: String) -> Unit,
    viewModel: PortalViewModel = viewModel(factory = PortalViewModel.Factory),
) {
    val state by viewModel.search.collectAsStateWithLifecycle()
    var showFilters by rememberSaveable { mutableStateOf(false) }

    if (showFilters) {
        FilterSheet(
            state = state,
            onToggleSource = viewModel::toggleSource,
            onDiet = viewModel::setDiet,
            onTime = viewModel::setMaxTime,
            onDifficulty = viewModel::setDifficulty,
            onNutrition = viewModel::setNutrition,
            onRating = viewModel::setMinRating,
            onReset = viewModel::resetFilters,
            onApply = {
                showFilters = false
                viewModel.search()
            },
            onDismiss = { showFilters = false },
        )
    }

    FoodioScaffold(
        title = stringResource(R.string.portal_title),
        actions = { SettingsMenuAction() },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            SearchBar(
                query = state.query,
                onQueryChange = viewModel::onQueryChange,
                onSearch = viewModel::search,
                filtersActive = state.filtersActive,
                onOpenFilters = { showFilters = true },
            )

            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                state.error != null -> CenteredMessage(state.error!!, MaterialTheme.colorScheme.error)

                !state.searched -> EmptyState(
                    title = stringResource(R.string.portal_start_title),
                    subtitle = stringResource(R.string.portal_start_subtitle),
                )

                state.results.isEmpty() -> EmptyState(
                    title = stringResource(R.string.portal_no_results_title),
                    subtitle = stringResource(R.string.portal_no_results_subtitle),
                )

                else -> Column(Modifier.fillMaxSize()) {
                    if (state.failedSources.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.portal_partial_error),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.TinyGap),
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = Dimens.ListBottomPadding),
                    ) {
                        items(state.results, key = { "${it.sourceId}:${it.id}" }) { item ->
                            ResultRow(item = item, onClick = { onOpenRecipe(item.sourceId, item.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    filtersActive: Boolean,
    onOpenFilters: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(Dimens.ScreenPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FoodioTextField(
            value = query,
            onValueChange = onQueryChange,
            label = stringResource(R.string.portal_search_hint),
            modifier = Modifier.weight(1f),
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            stringResource(R.string.portal_action_clear_query),
                        )
                    }
                }
            } else {
                null
            },
        )
        Spacer(Modifier.width(Dimens.SmallGap))
        // Aktive Filter werden über die Brand-Färbung des Buttons signalisiert.
        FilledIconButton(
            onClick = onOpenFilters,
            colors = if (filtersActive) {
                IconButtonDefaults.filledIconButtonColors(
                    containerColor = BrandBlue,
                    contentColor = BrandOrange,
                )
            } else {
                IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        ) {
            Icon(painterResource(R.drawable.ic_tune), stringResource(R.string.portal_action_filter))
        }
        Spacer(Modifier.width(Dimens.SmallGap))
        FilledIconButton(
            onClick = onSearch,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = BrandBlue,
                contentColor = BrandOrange,
            ),
        ) {
            Icon(painterResource(R.drawable.ic_search), stringResource(R.string.portal_action_search))
        }
    }
}

/**
 * Filter-Panel als Bottom-Sheet: Portalauswahl plus Ernährung, Zeit,
 * Schwierigkeit und Bewertung. „Anwenden" schließt das Sheet und löst die Suche
 * erneut aus; „Zurücksetzen" stellt alle Filter auf den Standard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(
    state: PortalUiState,
    onToggleSource: (String) -> Unit,
    onDiet: (Diet) -> Unit,
    onTime: (MaxTime) -> Unit,
    onDifficulty: (Difficulty) -> Unit,
    onNutrition: (Nutrition) -> Unit,
    onRating: (MinRating) -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = Dimens.SectionGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.SmallGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.filter_sheet_title), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onReset) { Text(stringResource(R.string.filter_reset)) }
            }

            // Portale (Mehrfachauswahl, deaktivierte Quellen nicht wählbar).
            FilterSectionTitle(stringResource(R.string.filter_sources))
            ChipFlow {
                state.sources.forEach { source ->
                    FilterChip(
                        selected = source.id in state.selectedSources,
                        enabled = source.enabled,
                        onClick = { onToggleSource(source.id) },
                        label = { Text(sourceChipLabel(source)) },
                    )
                }
            }

            SingleChoiceSection(
                title = stringResource(R.string.filter_rating),
                options = listOf(
                    MinRating.ANY to stringResource(R.string.rating_any),
                    MinRating.THREE to stringResource(R.string.rating_min3),
                    MinRating.FOUR to stringResource(R.string.rating_min4),
                    MinRating.FOUR_FIVE to stringResource(R.string.rating_min45),
                ),
                selected = state.minRating,
                onSelect = onRating,
            )

            SingleChoiceSection(
                title = stringResource(R.string.filter_diet),
                options = listOf(
                    Diet.ANY to stringResource(R.string.diet_any),
                    Diet.VEGETARIAN to stringResource(R.string.diet_vegetarian),
                    Diet.VEGAN to stringResource(R.string.diet_vegan),
                ),
                selected = state.diet,
                onSelect = onDiet,
            )

            SingleChoiceSection(
                title = stringResource(R.string.filter_time),
                options = listOf(
                    MaxTime.ANY to stringResource(R.string.time_any),
                    MaxTime.MIN_15 to stringResource(R.string.time_15),
                    MaxTime.MIN_30 to stringResource(R.string.time_30),
                    MaxTime.MIN_60 to stringResource(R.string.time_60),
                ),
                selected = state.maxTime,
                onSelect = onTime,
            )

            SingleChoiceSection(
                title = stringResource(R.string.filter_difficulty),
                options = listOf(
                    Difficulty.ANY to stringResource(R.string.difficulty_any),
                    Difficulty.EASY to stringResource(R.string.difficulty_easy),
                    Difficulty.MEDIUM to stringResource(R.string.difficulty_medium),
                    Difficulty.HARD to stringResource(R.string.difficulty_hard),
                ),
                selected = state.difficulty,
                onSelect = onDifficulty,
            )

            SingleChoiceSection(
                title = stringResource(R.string.filter_nutrition),
                options = listOf(
                    Nutrition.ANY to stringResource(R.string.nutrition_any),
                    Nutrition.LOW_CALORIE to stringResource(R.string.nutrition_low_calorie),
                    Nutrition.HIGH_PROTEIN to stringResource(R.string.nutrition_high_protein),
                    Nutrition.LOW_CARB to stringResource(R.string.nutrition_low_carb),
                ),
                selected = state.nutrition,
                onSelect = onNutrition,
            )

            Text(
                text = stringResource(R.string.filter_besteffort_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(onClick = onApply, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.filter_apply))
            }
        }
    }
}

/** Eine Einfachauswahl-Filtergruppe: Überschrift + umbrechende FilterChips. */
@Composable
private fun <T> SingleChoiceSection(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    FilterSectionTitle(title)
    ChipFlow {
        options.forEach { (value, label) ->
            FilterChip(
                selected = value == selected,
                onClick = { onSelect(value) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun FilterSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Umbrechende Chip-Reihe (ersetzt die früheren horizontal scrollenden Reihen). */
@Composable
private fun ChipFlow(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SmallGap),
        verticalArrangement = Arrangement.spacedBy(Dimens.TinyGap),
    ) { content() }
}

@Composable
private fun CenteredMessage(text: String, color: androidx.compose.ui.graphics.Color) {
    Box(Modifier.fillMaxSize().padding(Dimens.SectionGap), contentAlignment = Alignment.Center) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

@Composable
private fun ResultRow(item: PortalSearchItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SmallGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(Dimens.SmallGap))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (item.imageUrl != null) {
                AsyncImage(
                    model = item.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Column(
            Modifier.weight(1f).padding(start = Dimens.FieldGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.TinyGap),
        ) {
            Text(
                text = sourceName(item.sourceId),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = item.title.ifBlank { stringResource(R.string.recipe_unnamed) },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.votes > 0) {
                Text(
                    text = stringResource(R.string.portal_rating, item.rating, item.votes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Anzeigename einer Quelle (technische ID → lokalisierter String). */
@Composable
private fun sourceName(id: String): String = when (id) {
    ChefkochSource.ID -> stringResource(R.string.source_chefkoch)
    BellaCucinaSource.ID -> stringResource(R.string.source_bella_cucina)
    KochbarSource.ID -> stringResource(R.string.source_kochbar)
    DasKochrezeptSource.ID -> stringResource(R.string.source_daskochrezept)
    EssenUndTrinkenSource.ID -> stringResource(R.string.source_essen_und_trinken)
    MarcelPaaSource.ID -> stringResource(R.string.source_marcelpaa)
    KuechengoetterSource.ID -> stringResource(R.string.source_kuechengoetter)
    RezeptweltSource.ID -> stringResource(R.string.source_rezeptwelt)
    else -> id
}

/** Chip-Beschriftung inkl. Hinweis auf Login-Pflicht. */
@Composable
private fun sourceChipLabel(source: SourceInfo): String {
    val name = sourceName(source.id)
    return if (!source.enabled) "$name · ${stringResource(R.string.source_login_required)}" else name
}
