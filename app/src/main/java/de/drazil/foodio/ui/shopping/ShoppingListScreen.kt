package de.drazil.foodio.ui.shopping

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.drazil.foodio.R
import de.drazil.foodio.data.model.ShoppingItem
import de.drazil.foodio.ui.common.formatQuantity
import de.drazil.foodio.ui.components.DeleteConfirmDialog
import de.drazil.foodio.ui.components.EmptyState
import de.drazil.foodio.ui.components.FoodioCheckbox
import de.drazil.foodio.ui.components.FoodioFab
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.RowIconButton
import de.drazil.foodio.ui.components.SectionHeader
import de.drazil.foodio.ui.theme.BrandBlue
import de.drazil.foodio.ui.theme.BrandRed
import de.drazil.foodio.ui.theme.Dimens

/** Einkaufsliste (vormals ShoppingListFragment). */
@Composable
fun ShoppingListScreen(
    onAddItem: () -> Unit,
    onEditItem: (Long) -> Unit,
    bottomBar: @Composable () -> Unit,
    viewModel: ShoppingViewModel = viewModel(factory = ShoppingViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<ShoppingItem?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    FoodioScaffold(
        title = stringResource(R.string.app_name),
        bottomBar = bottomBar,
        actions = {
            if (state.doneItems.isNotEmpty()) {
                IconButton(onClick = { confirmClear = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete_sweep),
                        contentDescription = stringResource(R.string.action_clear_done),
                    )
                }
            }
        },
        floatingActionButton = {
            FoodioFab(
                onClick = onAddItem,
                icon = painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.action_add_item),
            )
        },
    ) { padding ->
        if (state.isEmpty && !state.loading) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                EmptyState(
                    title = stringResource(R.string.empty_title),
                    subtitle = stringResource(R.string.empty_subtitle),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(bottom = Dimens.ListBottomPadding),
            ) {
                items(state.openItems, key = { it.id }) { item ->
                    ShoppingRow(
                        item = item,
                        onToggle = { viewModel.toggleDone(item) },
                        onEdit = { onEditItem(item.id) },
                        onDelete = { pendingDelete = item },
                    )
                }
                if (state.doneItems.isNotEmpty()) {
                    item(key = "done_header") {
                        SectionHeader(stringResource(R.string.section_done))
                    }
                    items(state.doneItems, key = { it.id }) { item ->
                        ShoppingRow(
                            item = item,
                            onToggle = { viewModel.toggleDone(item) },
                            onEdit = { onEditItem(item.id) },
                            onDelete = { pendingDelete = item },
                        )
                    }
                }
            }
        }
    }

    DeleteConfirmDialog(
        pending = pendingDelete,
        message = { stringResource(R.string.confirm_delete_named, it.name.ifBlank { stringResource(R.string.item_unnamed) }) },
        onConfirm = { viewModel.deleteItem(it.id); pendingDelete = null },
        onDismiss = { pendingDelete = null },
    )

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = { Text(stringResource(R.string.confirm_clear_done)) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearDone(); confirmClear = false }) {
                    Text(stringResource(R.string.action_delete), color = BrandRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun ShoppingRow(
    item: ShoppingItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.SmallGap, vertical = Dimens.TinyGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FoodioCheckbox(checked = item.isDone, onCheckedChange = { onToggle() })
        Column(Modifier.weight(1f)) {
            Text(
                text = item.name.ifBlank { stringResource(R.string.item_unnamed) },
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (item.isDone) TextDecoration.LineThrough else null,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                val conditions = item.conditionList
                val suffix = if (conditions.isNotEmpty()) "  ·  ${conditions.joinToString(", ") { it.label }}" else ""
                Text(
                    text = "${formatQuantity(item.quantity)} ${item.measurementUnit.label}$suffix",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val shop = item.shopTarget
                if (shop != null) {
                    Icon(
                        painter = painterResource(R.drawable.ic_storefront),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = Dimens.SmallGap)
                            .size(18.dp),
                    )
                    Text(
                        text = shop.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = Dimens.TinyGap),
                    )
                }
            }
        }
        RowIconButton(painterResource(R.drawable.ic_edit), stringResource(R.string.action_edit), BrandBlue, onEdit)
        RowIconButton(painterResource(R.drawable.ic_delete), stringResource(R.string.action_delete), BrandRed, onDelete)
    }
}
