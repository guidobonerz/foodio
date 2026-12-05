package de.drazil.foodio.ui.goods

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalResources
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
import de.drazil.foodio.ui.components.DeleteConfirmSheet
import de.drazil.foodio.ui.components.deleteConfirmMessage
import de.drazil.foodio.ui.components.FoodioCheckbox
import de.drazil.foodio.ui.components.FoodioDropdownField
import de.drazil.foodio.ui.components.FoodioNumberField
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.FoodioTextField
import de.drazil.foodio.ui.components.PrimaryButton
import de.drazil.foodio.ui.components.RowIconButton
import de.drazil.foodio.ui.pantry.PantryViewModel
import de.drazil.foodio.ui.shopping.ShoppingViewModel
import de.drazil.foodio.ui.theme.BrandRed
import de.drazil.foodio.ui.theme.Dimens

/**
 * Gemeinsames Bearbeiten-Panel des Waren-Moduls (vormals getrennte Screens
 * für Einkauf und Vorrat): legt Artikel der Einkaufsliste oder Vorrat-Einträge
 * an bzw. bearbeitet sie. [isPantry] schaltet nur die Ziel-Liste um – die
 * Felder sind in beiden Modi identisch, inklusive der Gebinde-Felder (z. B.
 * 0,75 Liter je Flasche) und der Shop-Verwaltung (anlegen und löschen).
 */
@Composable
fun ItemEditScreen(
    itemId: Long,
    isPantry: Boolean,
    onDone: () -> Unit,
    shoppingViewModel: ShoppingViewModel = viewModel(factory = ShoppingViewModel.Factory),
    pantryViewModel: PantryViewModel = viewModel(factory = PantryViewModel.Factory),
) {
    val isNew = itemId == 0L
    // Für Enum-Labels in Nicht-Composable-Lambdas (Dropdown-Optionen).
    val resources = LocalResources.current
    // Namensvorschläge und Shops kommen aus demselben Stamm; hier durchgängig
    // über das Pantry-ViewModel bezogen, gebraucht werden sie in beiden Modi.
    val suggestions by pantryViewModel.nameSuggestions.collectAsStateWithLifecycle()
    val shops by pantryViewModel.shops.collectAsStateWithLifecycle()

    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf(MeasurementUnit.STUECK) }
    var selectedShopId by remember { mutableStateOf<Long?>(null) }
    var newShop by remember { mutableStateOf("") }
    var conditions by remember { mutableStateOf<Set<IngredientCondition>>(emptySet()) }
    // Inhalt eines Gebindes (z. B. 0,75 Liter je Flasche) – nur relevant,
    // wenn die gewählte Einheit keine Maßeinheit ist.
    var contentQuantity by remember { mutableStateOf("") }
    var contentUnit by remember { mutableStateOf(MeasurementUnit.LITER) }
    // Non-Food-Artikel (z. B. Spülmittel) landen in den Listen in einem
    // eigenen Abschnitt (im Einkauf innerhalb der jeweiligen Shop-Gruppe).
    var isNonFood by remember { mutableStateOf(false) }
    // Shop, dessen Löschung gerade zur Bestätigung ansteht.
    var pendingShopDelete by remember { mutableStateOf<Shop?>(null) }

    LaunchedEffect(itemId, isPantry) {
        if (!isNew) {
            if (isPantry) {
                pantryViewModel.loadItem(itemId)?.let {
                    name = it.name
                    quantity = formatQuantity(it.quantity)
                    unit = it.measurementUnit
                    selectedShopId = it.shopTarget?.id
                    conditions = it.conditionList.toSet()
                    contentQuantity = it.contentQuantity?.let(::formatQuantity).orEmpty()
                    contentUnit = it.contentMeasurementUnit ?: MeasurementUnit.LITER
                    isNonFood = it.isNonFood
                }
            } else {
                shoppingViewModel.loadItem(itemId)?.let {
                    name = it.name
                    quantity = formatQuantity(it.quantity)
                    unit = it.measurementUnit
                    selectedShopId = it.shopTarget?.id
                    conditions = it.conditionList.toSet()
                    contentQuantity = it.contentQuantity?.let(::formatQuantity).orEmpty()
                    contentUnit = it.contentMeasurementUnit ?: MeasurementUnit.LITER
                    isNonFood = it.isNonFood
                }
            }
        }
    }

    val showContent = !unit.isMeasure
    // Im Vorrat ist 0 erlaubt (Bestand aufgebraucht); im Einkauf muss die Menge > 0 sein.
    val qtyValid = quantity.toDoubleOrNull()?.let { if (isPantry) it >= 0 else it > 0 } == true
    // Inhalt ist optional; wenn etwas eingetragen ist, muss es eine Zahl > 0 sein.
    val contentValid = !showContent || contentQuantity.isBlank() ||
        contentQuantity.toDoubleOrNull()?.let { it > 0 } == true
    val canSave = name.isNotBlank() && qtyValid && contentValid

    val shopOptions: List<Shop?> = remember(shops) { listOf<Shop?>(null) + shops }
    val selectedShop: Shop? = shops.find { it.id == selectedShopId }

    // Beim Anlegen eines Einkaufsartikels sitzt der Speichern-Button oben –
    // so bleibt er auch bei offener Tastatur ohne Scrollen erreichbar.
    val saveOnTop = isNew && !isPantry
    val saveButton: @Composable (Modifier) -> Unit = { buttonModifier ->
        PrimaryButton(
            text = stringResource(R.string.action_save),
            onClick = {
                val qty = quantity.toDoubleOrNull() ?: 1.0
                val content = if (showContent) contentQuantity.toDoubleOrNull()?.takeIf { it > 0 } else null
                if (isPantry) {
                    pantryViewModel.saveItem(
                        itemId, name, qty, unit.name, conditions,
                        shopId = selectedShopId,
                        contentQuantity = content,
                        contentUnitName = content?.let { contentUnit.name },
                        isNonFood = isNonFood,
                    )
                } else {
                    shoppingViewModel.saveItem(
                        itemId, name, qty, unit.name, selectedShopId, conditions,
                        contentQuantity = content,
                        contentUnitName = content?.let { contentUnit.name },
                        isNonFood = isNonFood,
                    )
                }
                onDone()
            },
            enabled = canSave,
            icon = painterResource(R.drawable.ic_check),
            modifier = buttonModifier,
        )
    }

    // Non-Food-Checkbox samt Beschriftung; sitzt beim Anlegen eines
    // Einkaufsartikels oben neben dem Speichern-Button, sonst unten.
    val nonFoodToggle: @Composable (Modifier) -> Unit = { toggleModifier ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = toggleModifier.clickable { isNonFood = !isNonFood },
        ) {
            FoodioCheckbox(
                checked = isNonFood,
                onCheckedChange = { isNonFood = it },
            )
            Text(stringResource(R.string.field_non_food))
        }
    }

    FoodioScaffold(
        title = stringResource(
            when {
                isPantry && isNew -> R.string.title_new_pantry
                isPantry -> R.string.title_edit_pantry
                isNew -> R.string.title_new_item
                else -> R.string.title_edit_item
            },
        ),
        onBack = onDone,
    ) { padding ->
        // Scrollbar, damit auch auf kleinen Displays (oder mit offener Tastatur)
        // alle Felder samt Speichern-Button erreichbar bleiben.
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(Dimens.ScreenPadding)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Dimens.FieldGap),
        ) {
            if (saveOnTop) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SmallGap),
                ) {
                    saveButton(Modifier.weight(1f))
                    nonFoodToggle(Modifier)
                }
            }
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
                    modifier = Modifier.weight(2f),
                    isError = quantity.isNotBlank() && !qtyValid,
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
            if (showContent) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldGap)) {
                    FoodioNumberField(
                        value = contentQuantity,
                        onValueChange = { contentQuantity = it },
                        label = stringResource(R.string.field_content_quantity, stringResource(unit.labelRes)),
                        modifier = Modifier.weight(2f),
                        isError = contentQuantity.isNotBlank() && !contentValid,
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
            val noShopLabel = stringResource(R.string.shop_none)
            // Neben dem Shop-Feld lässt sich der gewählte Shop auch wieder
            // löschen (mit Rückfrage) – Artikel und Vorrat behalten dabei
            // ihre Einträge, nur die Zuordnung wird gelöst.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.SmallGap),
            ) {
                FoodioDropdownField(
                    label = stringResource(R.string.field_shop),
                    options = shopOptions,
                    selected = selectedShop,
                    optionLabel = { it?.name ?: noShopLabel },
                    onSelected = { selectedShopId = it?.id },
                    modifier = Modifier.weight(1f),
                )
                if (selectedShop != null) {
                    RowIconButton(
                        icon = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.action_delete_shop),
                        tint = BrandRed,
                        onClick = { pendingShopDelete = selectedShop },
                    )
                }
            }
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
                    pantryViewModel.addShop(newShop)
                    newShop = ""
                }) {
                    Text(stringResource(R.string.action_add))
                }
            }
            ConditionSelector(
                selected = conditions,
                onToggle = { c -> conditions = if (c in conditions) conditions - c else conditions + c },
            )
            if (!saveOnTop) {
                nonFoodToggle(Modifier.fillMaxWidth())
                saveButton(Modifier.padding(top = Dimens.SmallGap))
            }
        }
    }

    DeleteConfirmSheet(
        pending = pendingShopDelete,
        message = { deleteConfirmMessage(it.name) },
        onConfirm = { shop ->
            pantryViewModel.deleteShop(shop.id)
            if (selectedShopId == shop.id) selectedShopId = null
            pendingShopDelete = null
        },
        onDismiss = { pendingShopDelete = null },
    )
}
