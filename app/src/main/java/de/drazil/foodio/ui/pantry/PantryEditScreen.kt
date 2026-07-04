package de.drazil.foodio.ui.pantry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.drazil.foodio.R
import de.drazil.foodio.data.model.IngredientCondition
import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.ui.common.formatQuantity
import de.drazil.foodio.ui.components.AutocompleteField
import de.drazil.foodio.ui.components.ConditionSelector
import de.drazil.foodio.ui.components.FoodioDropdownField
import de.drazil.foodio.ui.components.FoodioNumberField
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.PrimaryButton
import de.drazil.foodio.ui.theme.Dimens

/** Vorrats-Eintrag anlegen/bearbeiten (vormals PantryEditFragment). */
@Composable
fun PantryEditScreen(
    itemId: Long,
    onDone: () -> Unit,
    viewModel: PantryViewModel = viewModel(factory = PantryViewModel.Factory),
) {
    val isNew = itemId == 0L
    val suggestions by viewModel.nameSuggestions.collectAsStateWithLifecycle()

    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf(MeasurementUnit.STUECK) }
    var conditions by remember { mutableStateOf<Set<IngredientCondition>>(emptySet()) }
    // Inhalt eines Gebindes (z. B. 0,75 Liter je Flasche) – nur relevant,
    // wenn die gewählte Einheit keine Maßeinheit ist.
    var contentQuantity by remember { mutableStateOf("") }
    var contentUnit by remember { mutableStateOf(MeasurementUnit.LITER) }

    LaunchedEffect(itemId) {
        if (!isNew) {
            viewModel.loadItem(itemId)?.let {
                name = it.name
                quantity = formatQuantity(it.quantity)
                unit = it.measurementUnit
                conditions = it.conditionList.toSet()
                contentQuantity = it.contentQuantity?.let(::formatQuantity).orEmpty()
                contentUnit = it.contentMeasurementUnit ?: MeasurementUnit.LITER
            }
        }
    }

    val showContent = !unit.isMeasure
    val qtyValid = quantity.toDoubleOrNull()?.let { it > 0 } == true
    // Inhalt ist optional; wenn etwas eingetragen ist, muss es eine Zahl > 0 sein.
    val contentValid = !showContent || contentQuantity.isBlank() ||
        contentQuantity.toDoubleOrNull()?.let { it > 0 } == true
    val canSave = name.isNotBlank() && qtyValid && contentValid

    FoodioScaffold(
        title = stringResource(if (isNew) R.string.title_new_pantry else R.string.title_edit_pantry),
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
                label = stringResource(R.string.field_name),
                suggestions = suggestions,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldGap)) {
                FoodioNumberField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = stringResource(R.string.field_quantity),
                    modifier = Modifier.weight(1f),
                    isError = quantity.isNotBlank() && !qtyValid,
                )
                FoodioDropdownField(
                    label = stringResource(R.string.field_unit),
                    options = MeasurementUnit.entries,
                    selected = unit,
                    optionLabel = { it.label },
                    onSelected = { unit = it },
                    modifier = Modifier.weight(1f),
                )
            }
            // Bei Gebinde-Einheiten (Flasche, Packung, …): optionaler Inhalt
            // eines Gebindes in einer Maßeinheit (z. B. 0,75 Liter je Flasche).
            if (showContent) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldGap)) {
                    FoodioNumberField(
                        value = contentQuantity,
                        onValueChange = { contentQuantity = it },
                        label = stringResource(R.string.field_content_quantity, unit.label),
                        modifier = Modifier.weight(1f),
                        isError = contentQuantity.isNotBlank() && !contentValid,
                    )
                    FoodioDropdownField(
                        label = stringResource(R.string.field_unit),
                        options = MeasurementUnit.MEASURE,
                        selected = contentUnit,
                        optionLabel = { it.label },
                        onSelected = { contentUnit = it },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            ConditionSelector(
                selected = conditions,
                onToggle = { c -> conditions = if (c in conditions) conditions - c else conditions + c },
            )
            PrimaryButton(
                text = stringResource(R.string.action_save),
                onClick = {
                    val qty = quantity.toDoubleOrNull() ?: 1.0
                    val content = if (showContent) contentQuantity.toDoubleOrNull()?.takeIf { it > 0 } else null
                    viewModel.saveItem(
                        itemId, name, qty, unit.name, conditions,
                        contentQuantity = content,
                        contentUnitName = content?.let { contentUnit.name },
                    )
                    onDone()
                },
                enabled = canSave,
                icon = painterResource(R.drawable.ic_check),
                modifier = Modifier.padding(top = Dimens.SmallGap),
            )
        }
    }
}
