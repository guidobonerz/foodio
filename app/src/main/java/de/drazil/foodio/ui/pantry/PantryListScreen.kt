package de.drazil.foodio.ui.pantry

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.drazil.foodio.R
import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.PantryItem
import de.drazil.foodio.ui.common.formatQuantity
import de.drazil.foodio.ui.components.DeleteConfirmDialog
import de.drazil.foodio.ui.components.deleteConfirmMessage
import de.drazil.foodio.ui.components.EmptyState
import de.drazil.foodio.ui.components.FoodioFab
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.RowIconButton
import de.drazil.foodio.ui.theme.BrandBlue
import de.drazil.foodio.ui.theme.BrandRed
import de.drazil.foodio.ui.theme.Dimens

/** Vorratsliste (vormals PantryListFragment). */
@Composable
fun PantryListScreen(
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    viewModel: PantryViewModel = viewModel(factory = PantryViewModel.Factory),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<PantryItem?>(null) }
    FoodioScaffold(
        title = stringResource(R.string.pantry_title),
        floatingActionButton = {
            FoodioFab(
                onClick = onAdd,
                icon = painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.action_add_pantry),
            )
        },
    ) { padding ->
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                EmptyState(
                    title = stringResource(R.string.pantry_empty_title),
                    subtitle = stringResource(R.string.pantry_empty_subtitle),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(bottom = Dimens.ListBottomPadding),
            ) {
                items(items, key = { it.id }) { item ->
                    PantryRow(item, onEdit = { onEdit(item.id) }, onDelete = { pendingDelete = item })
                }
            }
        }
    }

    DeleteConfirmDialog(
        pending = pendingDelete,
        message = { deleteConfirmMessage(it.name.ifBlank { stringResource(R.string.item_unnamed) }) },
        onConfirm = { viewModel.delete(it.id); pendingDelete = null },
        onDismiss = { pendingDelete = null },
    )
}

@Composable
private fun PantryRow(item: PantryItem, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = item.name.ifBlank { stringResource(R.string.item_unnamed) },
                style = MaterialTheme.typography.bodyLarge,
            )
            val conditions = item.conditionList
            val suffix = if (conditions.isNotEmpty()) "  ·  ${conditions.joinToString(", ") { it.label }}" else ""
            // Gebinde-Inhalt anzeigen, falls hinterlegt (z. B. „1 Flasche à 0,75 Liter").
            val content = item.contentQuantity?.let { cq ->
                " " + stringResource(
                    R.string.content_per_unit_label,
                    formatQuantity(cq),
                    (item.contentMeasurementUnit ?: MeasurementUnit.LITER).label,
                )
            }.orEmpty()
            Text(
                text = "${formatQuantity(item.quantity)} ${item.measurementUnit.label}$content$suffix",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RowIconButton(painterResource(R.drawable.ic_edit), stringResource(R.string.action_edit), BrandBlue, onEdit)
        RowIconButton(painterResource(R.drawable.ic_delete), stringResource(R.string.action_delete), BrandRed, onDelete)
    }
}
