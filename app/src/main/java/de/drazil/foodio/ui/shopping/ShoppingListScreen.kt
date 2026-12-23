package de.drazil.foodio.ui.shopping

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.drazil.foodio.R
import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.ui.common.formatQuantity
import de.drazil.foodio.ui.components.ActionsSheet
import de.drazil.foodio.ui.components.DeleteConfirmSheet
import de.drazil.foodio.ui.components.deleteConfirmMessage
import de.drazil.foodio.ui.components.EmptyState
import de.drazil.foodio.ui.components.FoodioCheckbox
import de.drazil.foodio.ui.components.NonFoodHeader
import de.drazil.foodio.ui.components.RowIconButton
import de.drazil.foodio.ui.components.SectionHeader
import de.drazil.foodio.ui.components.SheetAction
import de.drazil.foodio.ui.theme.BrandBlue
import de.drazil.foodio.ui.theme.BrandRed
import de.drazil.foodio.ui.theme.Dimens
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Einkaufs-Tab des Waren-Moduls (vormals eigener Screen). Nur hier werden die
 * offenen Artikel nach Shop gruppiert; Top-Bar, FAB und der Dialog „Erledigte
 * entfernen" liegen beim umgebenden [de.drazil.foodio.ui.goods.GoodsScreen].
 * Im [sortMode] lassen sich offene Artikel innerhalb ihres Abschnitts per
 * Ziehgriff verschieben.
 */
@Composable
fun ShoppingTab(
    viewModel: ShoppingViewModel,
    onEditItem: (Long) -> Unit,
    sortMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<ShoppingRowUi?>(null) }
    // Eintrag, dessen Aktions-Sheet (Drei-Punkte-Menü) gerade offen ist.
    var actionsItem by remember { mutableStateOf<ShoppingRowUi?>(null) }

    // Lokale Kopie für den Sortiermodus: Beim Ziehen ordnet sie sich sofort um,
    // gespeichert wird erst beim Loslassen.
    var sortGroups by remember { mutableStateOf(state.openGroups) }
    LaunchedEffect(state.openGroups) { sortGroups = state.openGroups }
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        // Kopfzeilen haben String-Keys und sind keine Ziele.
        val fromId = from.key as? Long
        val toId = to.key as? Long
        if (fromId != null && toId != null) sortGroups = sortGroups.moveItem(fromId, toId)
    }
    val groups = if (sortMode) sortGroups else state.openGroups

    if (state.isEmpty && !state.loading) {
        Box(modifier) {
            EmptyState(
                title = stringResource(R.string.empty_title),
                subtitle = stringResource(R.string.empty_subtitle),
            )
        }
    } else {
        // Zeile eines offenen Artikels, im Sortiermodus mit Ziehgriff.
        val openRow: @Composable LazyItemScope.(ShoppingRowUi, Boolean) -> Unit = { item, showShop ->
            ReorderableItem(reorderState, key = item.id, enabled = sortMode) { isDragging ->
                Surface(shadowElevation = if (isDragging) 4.dp else 0.dp) {
                    ShoppingRow(
                        item = item,
                        showShop = showShop,
                        onToggle = { viewModel.toggleDone(item) },
                        onEdit = { onEditItem(item.id) },
                        onShowActions = { actionsItem = item },
                        dragHandleModifier = if (sortMode) {
                            Modifier.draggableHandle(
                                onDragStopped = {
                                    viewModel.saveSortOrder(sortGroups.sectionOf(item.id).map { it.id })
                                },
                            )
                        } else {
                            null
                        },
                    )
                }
            }
        }
        LazyColumn(
            modifier = modifier,
            state = listState,
            contentPadding = PaddingValues(bottom = Dimens.ListBottomPadding),
        ) {
            // Offene Artikel nach Shop gruppiert (analog Rezept-Etappen):
            // Artikel ohne Shop zuerst, dann je Shop ein Abschnitt. Innerhalb
            // jeder Gruppe stehen Lebensmittel zuerst; Non-Food-Artikel folgen
            // unter einer eigenen Unterüberschrift.
            groups.forEach { group ->
                if (group.shopName != null) {
                    item(key = "shop_${group.shopName}") {
                        ShopHeader(group.shopName)
                    }
                }
                items(group.foodItems, key = { it.id }) { item ->
                    // Shop steht schon in der Kopfzeile des Abschnitts.
                    openRow(item, group.shopName == null)
                }
                if (group.nonFoodItems.isNotEmpty()) {
                    item(key = "nonfood_${group.shopName}") {
                        NonFoodHeader()
                    }
                    items(group.nonFoodItems, key = { it.id }) { item ->
                        openRow(item, group.shopName == null)
                    }
                }
            }
            if (state.doneItems.isNotEmpty()) {
                item(key = "done_header") {
                    SectionHeader(stringResource(R.string.section_done))
                }
                items(state.doneItems, key = { it.id }) { item ->
                    ShoppingRow(
                        item = item,
                        showShop = true,
                        onToggle = { viewModel.toggleDone(item) },
                        onEdit = { onEditItem(item.id) },
                        onShowActions = { actionsItem = item },
                    )
                }
            }
        }
    }

    DeleteConfirmSheet(
        pending = pendingDelete,
        message = { deleteConfirmMessage(it.name.ifBlank { stringResource(R.string.item_unnamed) }) },
        onConfirm = { viewModel.deleteItem(it.id); pendingDelete = null },
        onDismiss = { pendingDelete = null },
    )

    actionsItem?.let { item ->
        ActionsSheet(
            title = item.name.ifBlank { stringResource(R.string.item_unnamed) },
            onDismiss = { actionsItem = null },
        ) {
            SheetAction(
                icon = painterResource(R.drawable.ic_edit),
                label = stringResource(R.string.action_edit),
                tint = BrandBlue,
                onClick = {
                    actionsItem = null
                    onEditItem(item.id)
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

/** Abschnitts-Kopfzeile eines Shops (analog zur Etappen-Überschrift im Rezept). */
@Composable
private fun ShopHeader(name: String) {
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(Modifier.padding(horizontal = Dimens.SmallGap, vertical = Dimens.TinyGap))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = Dimens.SmallGap),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_storefront),
                contentDescription = null,
                tint = BrandBlue,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = BrandBlue,
                modifier = Modifier.padding(start = Dimens.TinyGap),
            )
        }
    }
}

@Composable
private fun ShoppingRow(
    item: ShoppingRowUi,
    showShop: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onShowActions: () -> Unit,
    /** Gesetzt im Sortiermodus: Ziehgriff statt Aktions-Menü, Antippen öffnet nichts. */
    dragHandleModifier: Modifier? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = dragHandleModifier == null, onClick = onEdit)
            .padding(horizontal = Dimens.SmallGap, vertical = Dimens.TinyGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Größer als der Material-Standard (20 dp), damit das Abhaken beim
        // Einkaufen gut trifft; die Skalierung bleibt im 48-dp-Touch-Bereich.
        FoodioCheckbox(
            checked = item.isDone,
            onCheckedChange = { onToggle() },
            modifier = Modifier.scale(1.8f),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = item.name.ifBlank { stringResource(R.string.item_unnamed) },
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (item.isDone) TextDecoration.LineThrough else null,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Gebinde-Inhalt und Zustände anhängen (analog zur Vorrat-Zeile,
                // z. B. „1 Flasche à 0,75 Liter  ·  frisch").
                val resources = LocalResources.current
                val content = item.contentQuantity?.let { cq ->
                    " " + stringResource(
                        R.string.content_per_unit_label,
                        formatQuantity(cq),
                        stringResource((item.contentUnit ?: MeasurementUnit.LITER).labelRes),
                    )
                }.orEmpty()
                val suffix = item.conditions.takeIf { it.isNotEmpty() }
                    ?.joinToString(", ") { resources.getString(it.labelRes) }
                    ?.let { "  ·  $it" }
                    .orEmpty()
                Text(
                    text = "${formatQuantity(item.quantity)} ${stringResource(item.unit.labelRes)}$content$suffix",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (showShop && item.shopName != null) {
                    Icon(
                        painter = painterResource(R.drawable.ic_storefront),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = Dimens.SmallGap)
                            .size(18.dp),
                    )
                    Text(
                        text = item.shopName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = Dimens.TinyGap),
                    )
                }
            }
        }
        // Alle Aktionen stecken hinter dem Drei-Punkte-Menü (Aktions-Sheet).
        if (dragHandleModifier == null) {
            RowIconButton(painterResource(R.drawable.ic_more_vert), stringResource(R.string.action_more), BrandBlue, onShowActions)
        } else {
            Box(
                modifier = dragHandleModifier.size(Dimens.IconButtonSize),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_drag_handle),
                    contentDescription = stringResource(R.string.action_drag_item),
                    tint = BrandBlue,
                )
            }
        }
    }
}
