package de.drazil.foodio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.drazil.foodio.R
import de.drazil.foodio.data.model.IngredientCondition
import de.drazil.foodio.ui.theme.Dimens

/**
 * Mehrfachauswahl der [IngredientCondition]s als umbrechende Filter-Chips.
 * Gemeinsam genutzt von den Editoren für Artikel, Vorrat und Rezept-Zutaten.
 */
@Composable
fun ConditionSelector(
    selected: Set<IngredientCondition>,
    onToggle: (IngredientCondition) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.field_condition),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SmallGap)) {
            IngredientCondition.entries.forEach { condition ->
                FilterChip(
                    selected = condition in selected,
                    onClick = { onToggle(condition) },
                    label = { Text(stringResource(condition.labelRes)) },
                )
            }
        }
    }
}
