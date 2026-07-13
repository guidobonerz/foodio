package de.drazil.foodio.ui.recipe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import de.drazil.foodio.data.model.RecipeIngredient
import de.drazil.foodio.ui.common.formatQuantity
import de.drazil.foodio.ui.components.FoodioCheckbox
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.PrimaryButton
import de.drazil.foodio.ui.theme.Dimens

/**
 * Zutaten eines Rezepts (in der gewählten Portionsmenge) auf die Einkaufsliste
 * übernehmen. Was laut Vorrat schon zu Hause ist, ist vorab abgewählt
 * (vormals TransferFragment).
 */
@Composable
fun TransferScreen(
    recipeId: Long,
    portions: Int,
    onConfirmed: () -> Unit,
    onBack: () -> Unit,
    viewModel: RecipeViewModel = viewModel(factory = RecipeViewModel.Factory),
) {
    val pantry by viewModel.pantry.collectAsStateWithLifecycle()
    var detail by remember { mutableStateOf<RecipeDetail?>(null) }

    LaunchedEffect(recipeId) { detail = viewModel.loadRecipe(recipeId) }

    val base = (detail?.recipe?.servings ?: 1).coerceAtLeast(1)
    // Alle Zutaten übernehmen: Rezept-Ebene UND alle Etappen.
    val scaled: List<RecipeIngredient> = remember(detail, portions) {
        detail?.allIngredients?.map { it.scaledTo(base, portions) } ?: emptyList()
    }
    val pantryNames = remember(pantry) {
        pantry.map { it.name.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
    }
    // Eine Zutat gilt als vorhanden, wenn ihr Name ODER eine ihrer Alternativen
    // im Vorrat liegt (z. B. Zutat „Butter" mit Alternative „Margarine").
    fun inPantry(ingredient: RecipeIngredient): Boolean =
        (listOf(ingredient.name) + ingredient.alternativeNames)
            .any { pantryNames.contains(it.trim().lowercase()) }

    val selected = remember { mutableStateMapOf<Long, Boolean>() }
    LaunchedEffect(scaled) {
        if (selected.isEmpty() && scaled.isNotEmpty()) {
            scaled.forEach { selected[it.id] = !inPantry(it) }
        }
    }

    val confirmEnabled = scaled.any { selected[it.id] == true }

    FoodioScaffold(title = stringResource(R.string.transfer_title), onBack = onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.ScreenPadding),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.transfer_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = Dimens.SmallGap),
                    )
                }
                items(scaled, key = { it.id }) { ing ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FoodioCheckbox(
                            checked = selected[ing.id] == true,
                            onCheckedChange = { selected[ing.id] = it },
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "${ing.name} – ${formatQuantity(ing.quantity)} ${stringResource(ing.measurementUnit.labelRes)}",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            if (inPantry(ing)) {
                                Text(
                                    text = stringResource(R.string.transfer_in_pantry),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            PrimaryButton(
                text = stringResource(R.string.action_confirm),
                onClick = {
                    viewModel.addToShoppingList(scaled.filter { selected[it.id] == true })
                    onConfirmed()
                },
                enabled = confirmEnabled,
                icon = painterResource(R.drawable.ic_add_shopping_cart),
                modifier = Modifier.padding(Dimens.ScreenPadding),
            )
        }
    }
}
