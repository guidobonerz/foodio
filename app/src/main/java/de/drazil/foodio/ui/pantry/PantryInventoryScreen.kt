package de.drazil.foodio.ui.pantry

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.drazil.foodio.R
import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.model.PantryItem
import de.drazil.foodio.ui.common.formatQuantity
import de.drazil.foodio.ui.components.EmptyState
import de.drazil.foodio.ui.components.FoodioCheckbox
import de.drazil.foodio.ui.components.FoodioFab
import de.drazil.foodio.ui.components.FoodioNumberField
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.theme.Dimens

/**
 * Inventur: den Vorrat durchgehen, Mengen direkt anpassen und Gezähltes
 * abhaken. Mengenänderungen werden sofort gespeichert; der Zähl-Status ist
 * bewusst flüchtig (jede Inventur startet frisch).
 */
@Composable
fun PantryInventoryScreen(
    onDone: () -> Unit,
    viewModel: PantryViewModel = viewModel(factory = PantryViewModel.Factory),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    var counted by remember { mutableStateOf<Set<Long>>(emptySet()) }

    FoodioScaffold(
        title = stringResource(R.string.pantry_inventory_title),
        onBack = onDone,
        floatingActionButton = {
            FoodioFab(
                onClick = onDone,
                icon = painterResource(R.drawable.ic_check),
                contentDescription = stringResource(R.string.action_save),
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
                item(key = "progress") {
                    Column(Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SmallGap)) {
                        Text(
                            text = stringResource(R.string.inventory_progress, counted.size, items.size),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.inventory_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(items, key = { it.id }) { item ->
                    InventoryRow(
                        item = item,
                        counted = item.id in counted,
                        onCountedChange = { checked ->
                            counted = if (checked) counted + item.id else counted - item.id
                        },
                        onQuantityChange = { viewModel.setQuantity(item.id, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun InventoryRow(
    item: PantryItem,
    counted: Boolean,
    onCountedChange: (Boolean) -> Unit,
    onQuantityChange: (Double) -> Unit,
) {
    // Lokaler Feldtext, damit unfertige Eingaben („2," oder leer) nicht sofort
    // vom DB-Flow überschrieben werden; gültige Werte speichern direkt. Der
    // Schlüssel item.quantity zieht externe Änderungen (z. B. Scan) nach.
    var text by remember(item.quantity) { mutableStateOf(formatQuantity(item.quantity)) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.TinyGap)
            .alpha(if (counted) 0.5f else 1f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FoodioCheckbox(checked = counted, onCheckedChange = onCountedChange)
        Column(Modifier.weight(1f).padding(end = Dimens.SmallGap)) {
            Text(
                text = item.name.ifBlank { stringResource(R.string.item_unnamed) },
                style = MaterialTheme.typography.bodyLarge,
            )
            // Gebinde-Inhalt als Orientierung beim Zählen (z. B. „à 0,75 Liter").
            item.contentQuantity?.let { cq ->
                Text(
                    text = stringResource(
                        R.string.content_per_unit_label,
                        formatQuantity(cq),
                        stringResource((item.contentMeasurementUnit ?: MeasurementUnit.LITER).labelRes),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        FoodioNumberField(
            value = text,
            onValueChange = { new ->
                text = new
                new.replace(',', '.').toDoubleOrNull()?.let { onQuantityChange(it.coerceAtLeast(0.0)) }
            },
            label = stringResource(item.measurementUnit.labelRes),
            modifier = Modifier.width(180.dp),
        )
    }
}
