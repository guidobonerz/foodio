package de.drazil.foodio.ui.pantry

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.drazil.foodio.R
import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.PantryItem
import de.drazil.foodio.ui.common.formatQuantity
import de.drazil.foodio.ui.components.ActionsSheet
import de.drazil.foodio.ui.components.DeleteConfirmSheet
import de.drazil.foodio.ui.components.deleteConfirmMessage
import de.drazil.foodio.ui.components.EmptyState
import de.drazil.foodio.ui.components.NonFoodHeader
import de.drazil.foodio.ui.components.RowIconButton
import de.drazil.foodio.ui.components.SheetAction
import de.drazil.foodio.ui.theme.BrandBlue
import de.drazil.foodio.ui.theme.BrandRed
import de.drazil.foodio.ui.theme.Dimens
import kotlinx.coroutines.launch

/**
 * Vorrats-Tab des Waren-Moduls (vormals eigener Screen). Die Liste bleibt
 * bewusst flach (alphabetisch), nur Non-Food-Einträge stehen in einem eigenen
 * Abschnitt am Ende – nach Shop gruppiert wird nur der Einkauf;
 * Top-Bar, FAB und Inventur-Einstieg liegen beim umgebenden
 * [de.drazil.foodio.ui.goods.GoodsScreen].
 */
@Composable
fun PantryTab(
    viewModel: PantryViewModel,
    onEdit: (Long) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var pendingDelete by remember { mutableStateOf<PantryItem?>(null) }
    // Eintrag, dessen Aktions-Sheet (Drei-Punkte-Menü) gerade offen ist.
    var actionsItem by remember { mutableStateOf<PantryItem?>(null) }

    if (items.isEmpty()) {
        Box(modifier) {
            EmptyState(
                title = stringResource(R.string.pantry_empty_title),
                subtitle = stringResource(R.string.pantry_empty_subtitle),
            )
        }
    } else {
        // Lebensmittel zuerst (alphabetisch), Non-Food-Einträge folgen unter
        // einer eigenen Unterüberschrift – analog zur Einkaufsliste.
        val (nonFoodItems, foodItems) = items.partition { it.isNonFood }
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(bottom = Dimens.ListBottomPadding),
        ) {
            items(foodItems, key = { it.id }) { item ->
                PantryRow(
                    item = item,
                    onClick = { onEdit(item.id) },
                    onShowActions = { actionsItem = item },
                )
            }
            if (nonFoodItems.isNotEmpty()) {
                item(key = "nonfood_header") {
                    NonFoodHeader()
                }
                items(nonFoodItems, key = { it.id }) { item ->
                    PantryRow(
                        item = item,
                        onClick = { onEdit(item.id) },
                        onShowActions = { actionsItem = item },
                    )
                }
            }
        }
    }

    DeleteConfirmSheet(
        pending = pendingDelete,
        message = { deleteConfirmMessage(it.name.ifBlank { stringResource(R.string.item_unnamed) }) },
        onConfirm = { viewModel.delete(it.id); pendingDelete = null },
        onDismiss = { pendingDelete = null },
    )

    actionsItem?.let { item ->
        val addedMsg = stringResource(R.string.transfer_done_generic)
        ActionsSheet(
            title = item.name.ifBlank { stringResource(R.string.item_unnamed) },
            onDismiss = { actionsItem = null },
        ) {
            SheetAction(
                icon = painterResource(R.drawable.ic_add_shopping_cart),
                label = stringResource(R.string.action_transfer_to_list),
                tint = BrandBlue,
                onClick = {
                    viewModel.addToShoppingList(item)
                    scope.launch { snackbarHostState.showSnackbar(addedMsg) }
                    actionsItem = null
                },
            )
            SheetAction(
                icon = painterResource(R.drawable.ic_edit),
                label = stringResource(R.string.action_edit),
                tint = BrandBlue,
                onClick = {
                    actionsItem = null
                    onEdit(item.id)
                },
            )
            SheetAction(
                icon = painterResource(R.drawable.ic_delete),
                label = stringResource(R.string.action_delete),
                tint = BrandRed,
                onClick = {
                    pendingDelete = item
                    actionsItem = null
                },
            )
        }
    }
}

@Composable
private fun PantryRow(item: PantryItem, onClick: () -> Unit, onShowActions: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = item.name.ifBlank { stringResource(R.string.item_unnamed) },
                style = MaterialTheme.typography.bodyLarge,
            )
            val resources = LocalResources.current
            val conditions = item.conditionList
            val suffix = if (conditions.isNotEmpty()) {
                "  ·  ${conditions.joinToString(", ") { resources.getString(it.labelRes) }}"
            } else {
                ""
            }
            // Gebinde-Inhalt anzeigen, falls hinterlegt (z. B. „1 Flasche à 0,75 Liter").
            val content = item.contentQuantity?.let { cq ->
                " " + stringResource(
                    R.string.content_per_unit_label,
                    formatQuantity(cq),
                    stringResource((item.contentMeasurementUnit ?: MeasurementUnit.LITER).labelRes),
                )
            }.orEmpty()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${formatQuantity(item.quantity)} ${stringResource(item.measurementUnit.labelRes)}$content$suffix",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val shopName = item.shopTarget?.name
                if (shopName != null) {
                    Icon(
                        painter = painterResource(R.drawable.ic_storefront),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = Dimens.SmallGap)
                            .size(18.dp),
                    )
                    Text(
                        text = shopName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = Dimens.TinyGap),
                    )
                }
            }
        }
        // Alle Aktionen stecken hinter dem Drei-Punkte-Menü (Aktions-Sheet).
        RowIconButton(painterResource(R.drawable.ic_more_vert), stringResource(R.string.action_more), BrandBlue, onShowActions)
    }
}
