package de.drazil.foodio.ui.recipe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.drazil.foodio.R
import de.drazil.foodio.data.model.IngredientCondition
import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.ui.components.AutocompleteField
import de.drazil.foodio.ui.components.ConditionSelector
import de.drazil.foodio.ui.components.FoodioDropdownField
import de.drazil.foodio.ui.components.FoodioNumberField
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.FoodioTextField
import de.drazil.foodio.ui.components.PrimaryButton
import de.drazil.foodio.ui.theme.Dimens

/**
 * Zutat anlegen ([index] < 0) oder bearbeiten (vormals IngredientEditFragment).
 * Die Vorbelegung beim Bearbeiten wird anhand von [recipeId]/[index] direkt aus
 * der DB geladen, statt sie über Navigations-Argumente zu reichen.
 */
@Composable
fun IngredientEditScreen(
    recipeId: Long,
    stageId: Long,
    index: Int,
    onDone: () -> Unit,
    viewModel: RecipeViewModel = viewModel(factory = RecipeViewModel.Factory),
) {
    val suggestions by viewModel.nameSuggestions.collectAsStateWithLifecycle()
    val isNew = index < 0
    // Für Enum-Labels in Nicht-Composable-Lambdas (Dropdown-Optionen).
    val resources = LocalResources.current

    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf(MeasurementUnit.STUECK) }
    var conditions by remember { mutableStateOf<Set<IngredientCondition>>(emptySet()) }
    var alternatives by remember { mutableStateOf("") }
    // Inhalt eines Gebindes (z. B. 0,75 Liter je Flasche) – nur relevant,
    // wenn die gewählte Einheit keine Maßeinheit ist.
    var contentQuantity by remember { mutableStateOf("") }
    var contentUnit by remember { mutableStateOf(MeasurementUnit.LITER) }
    var prefilled by remember { mutableStateOf(isNew) }

    // Abschnittswahl: die Zutat kann (auch) einer Etappe zugeordnet/verschoben werden.
    var targetStageId by remember { mutableStateOf(stageId) }
    var stageOptions by remember { mutableStateOf<List<Pair<Long, String>>>(emptyList()) }

    LaunchedEffect(recipeId) { stageOptions = viewModel.loadStageOptions(recipeId) }

    LaunchedEffect(recipeId, stageId, index) {
        if (!isNew && !prefilled) {
            viewModel.loadIngredient(recipeId, stageId, index)?.let {
                name = it.name
                quantity = it.quantity
                unit = it.unit
                conditions = it.conditions
                alternatives = it.alternatives
                contentQuantity = it.contentQuantity
                contentUnit = it.contentUnit
            }
            prefilled = true
        }
    }

    FoodioScaffold(
        title = stringResource(if (isNew) R.string.title_new_ingredient else R.string.title_edit_ingredient),
        onBack = onDone,
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(Dimens.ScreenPadding)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Dimens.FieldGap),
        ) {
            AutocompleteField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.field_ingredient_name),
                suggestions = suggestions,
            )
            FoodioTextField(
                value = alternatives,
                onValueChange = { alternatives = it },
                label = stringResource(R.string.field_alternatives),
                singleLine = false,
                supportingText = stringResource(R.string.field_alternatives_hint),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldGap)) {
                FoodioNumberField(
                    value = quantity,
                    onValueChange = { input ->
                        // Nur Ziffern, Punkt und Komma erlauben; Komma zu Punkt.
                        quantity = input.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
                    },
                    label = stringResource(R.string.field_quantity),
                    modifier = Modifier.weight(2f),
                )
                FoodioDropdownField(
                    label = stringResource(R.string.field_unit),
                    options = MeasurementUnit.entries,
                    selected = unit,
                    optionLabel = { resources.getString(it.labelRes) },
                    onSelected = { unit = it },
                    modifier = Modifier.weight(1f),
                )
            }
            // Bei Gebinde-Einheiten (Flasche, Packung, …): optionaler Inhalt
            // eines Gebindes in einer Maßeinheit (z. B. 0,75 Liter je Flasche).
            if (!unit.isMeasure) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldGap)) {
                    FoodioNumberField(
                        value = contentQuantity,
                        onValueChange = { input ->
                            contentQuantity = input.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
                        },
                        label = stringResource(R.string.field_content_quantity, stringResource(unit.labelRes)),
                        modifier = Modifier.weight(2f),
                    )
                    FoodioDropdownField(
                        label = stringResource(R.string.field_unit),
                        options = MeasurementUnit.MEASURE,
                        selected = contentUnit,
                        optionLabel = { resources.getString(it.labelRes) },
                        onSelected = { contentUnit = it },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            ConditionSelector(
                selected = conditions,
                onToggle = { c -> conditions = if (c in conditions) conditions - c else conditions + c },
            )
            // Etappen-Zuordnung nur anbieten, wenn das Rezept Etappen hat.
            if (stageOptions.isNotEmpty()) {
                val noneLabel = stringResource(R.string.stage_none)
                val unnamedLabel = stringResource(R.string.stage_unnamed)
                val sectionOptions = remember(stageOptions, noneLabel, unnamedLabel) {
                    listOf(0L to noneLabel) + stageOptions.map { it.first to it.second.ifBlank { unnamedLabel } }
                }
                val selectedSection = sectionOptions.firstOrNull { it.first == targetStageId } ?: sectionOptions.first()
                FoodioDropdownField(
                    label = stringResource(R.string.field_stage),
                    options = sectionOptions,
                    selected = selectedSection,
                    optionLabel = { it.second },
                    onSelected = { targetStageId = it.first },
                )
            }
            PrimaryButton(
                text = stringResource(R.string.action_save),
                onClick = {
                    viewModel.addOrUpdateIngredient(
                        recipeId,
                        stageId,
                        index,
                        IngredientInput(
                            name = name,
                            quantity = quantity.ifBlank { "1" },
                            unit = unit,
                            alternatives = alternatives,
                            conditions = conditions,
                            contentQuantity = contentQuantity,
                            contentUnit = contentUnit,
                        ),
                        targetStageId = targetStageId,
                    )
                    onDone()
                },
                enabled = name.isNotBlank(),
                icon = painterResource(R.drawable.ic_check),
                modifier = Modifier.padding(top = Dimens.SmallGap),
            )
        }
    }
}
