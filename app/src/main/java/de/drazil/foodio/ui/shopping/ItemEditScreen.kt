package de.drazil.foodio.ui.shopping

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.drazil.foodio.R
import de.drazil.foodio.data.model.IngredientCondition
import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.Shop
import de.drazil.foodio.ui.common.formatQuantity
import de.drazil.foodio.ui.components.AutocompleteField
import de.drazil.foodio.ui.components.ConditionSelector
import de.drazil.foodio.ui.components.FoodioDropdownField
import de.drazil.foodio.ui.components.FoodioNumberField
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.FoodioTextField
import de.drazil.foodio.ui.components.PrimaryButton
import de.drazil.foodio.ui.theme.Dimens

/** Artikel anlegen/bearbeiten (vormals ItemEditFragment). */
@Composable
fun ItemEditScreen(
    itemId: Long,
    onDone: () -> Unit,
    viewModel: ShoppingViewModel = viewModel(factory = ShoppingViewModel.Factory),
) {
    val isNew = itemId == 0L
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val suggestions by viewModel.nameSuggestions.collectAsStateWithLifecycle()

    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf(MeasurementUnit.STUECK) }
    var selectedShopId by remember { mutableStateOf<Long?>(null) }
    var newShop by remember { mutableStateOf("") }
    var conditions by remember { mutableStateOf<Set<IngredientCondition>>(emptySet()) }

    LaunchedEffect(itemId) {
        if (!isNew) {
            viewModel.loadItem(itemId)?.let {
                name = it.name
                quantity = formatQuantity(it.quantity)
                unit = it.measurementUnit
                selectedShopId = it.shopTarget?.id
                conditions = it.conditionList.toSet()
            }
        }
    }

    val qtyValid = quantity.toDoubleOrNull()?.let { it > 0 } == true
    val canSave = name.isNotBlank() && qtyValid

    val shopOptions: List<Shop?> = remember(state.shops) { listOf<Shop?>(null) + state.shops }
    val selectedShop: Shop? = state.shops.find { it.id == selectedShopId }

    FoodioScaffold(
        title = stringResource(if (isNew) R.string.title_new_item else R.string.title_edit_item),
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
            val noShopLabel = stringResource(R.string.shop_none)
            FoodioDropdownField(
                label = stringResource(R.string.field_shop),
                options = shopOptions,
                selected = selectedShop,
                optionLabel = { it?.name ?: noShopLabel },
                onSelected = { selectedShopId = it?.id },
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.SmallGap),
            ) {
                FoodioTextField(
                    value = newShop,
                    onValueChange = { newShop = it },
                    label = stringResource(R.string.field_new_shop),
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = {
                    viewModel.addShop(newShop)
                    newShop = ""
                }) {
                    Text(stringResource(R.string.action_add))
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
                    viewModel.saveItem(itemId, name, qty, unit.name, selectedShopId, conditions)
                    onDone()
                },
                enabled = canSave,
                icon = painterResource(R.drawable.ic_check),
                modifier = Modifier.padding(top = Dimens.SmallGap),
            )
        }
    }
}
