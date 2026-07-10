package de.drazil.foodio.ui.recipe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.material3.RichTextEditor
import de.drazil.foodio.R
import de.drazil.foodio.ui.components.FoodioNumberField
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.FoodioTextField
import de.drazil.foodio.ui.components.InsertAmountButton
import de.drazil.foodio.ui.components.PrimaryButton
import de.drazil.foodio.ui.components.RichTextToolbar
import de.drazil.foodio.ui.components.loadSteps
import de.drazil.foodio.ui.theme.Dimens

/**
 * Rezept-Stammdaten anlegen/bearbeiten: Titel, Portionen, Zubereitung.
 * Zutaten werden im Rezeptdetail gepflegt (vormals RecipeEditFragment).
 */
@Composable
fun RecipeEditScreen(
    recipeId: Long,
    onDone: () -> Unit,
    viewModel: RecipeViewModel = viewModel(factory = RecipeViewModel.Factory),
) {
    val isNew = recipeId == 0L
    var title by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf(false) }
    // Neue Rezepte starten mit 1 Portion.
    var servings by remember { mutableStateOf("1") }
    val stepsState = rememberRichTextState()
    // Zutatnamen für die Mengen-Platzhalter im Zubereitungstext.
    var ingredientNames by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(recipeId) {
        if (!isNew) {
            viewModel.loadRecipe(recipeId)?.let { d ->
                title = d.recipe.title
                stepsState.loadSteps(d.recipe.steps)
                servings = d.recipe.servings.coerceAtLeast(1).toString()
                ingredientNames = d.allIngredients.map { it.name.trim() }
                    .filter { it.isNotEmpty() }.distinct()
            }
        }
    }

    val onSave: () -> Unit = {
        if (title.isBlank()) {
            titleError = true
        } else {
            val portions = servings.toIntOrNull()?.coerceAtLeast(1) ?: 1
            // Zubereitung als HTML speichern (Formatierung bleibt erhalten).
            viewModel.saveRecipeMetadata(recipeId, title, stepsState.toHtml(), portions)
            onDone()
        }
    }

    FoodioScaffold(
        title = stringResource(if (isNew) R.string.title_new_recipe else R.string.title_edit_recipe),
        onBack = onDone,
        // Speichern-Button dauerhaft im Footer (immer sichtbar, auch beim Scrollen).
        bottomBar = { SaveBar(onSave = onSave) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(Dimens.ScreenPadding)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Dimens.FieldGap),
        ) {
            FoodioTextField(
                value = title,
                onValueChange = { title = it; titleError = false },
                label = stringResource(R.string.field_recipe_title),
                isError = titleError,
                supportingText = if (titleError) stringResource(R.string.error_recipe_title_required) else null,
            )
            FoodioNumberField(
                value = servings,
                onValueChange = { servings = it },
                label = stringResource(R.string.field_recipe_servings),
                keyboardType = KeyboardType.Number,
                minValue = 1.0,
            )
            Text(
                text = stringResource(R.string.field_recipe_steps),
                style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                RichTextToolbar(stepsState, modifier = Modifier.weight(1f))
                InsertAmountButton(
                    ingredientNames = ingredientNames,
                    onInsert = { name -> stepsState.addTextAfterSelection(amountPlaceholder(name)) },
                )
            }
            RichTextEditor(
                state = stepsState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp),
            )
        }
    }
}

/** Fester Footer mit dem Speichern-Button. */
@Composable
private fun SaveBar(onSave: () -> Unit) {
    Surface(shadowElevation = 8.dp) {
        PrimaryButton(
            text = stringResource(R.string.action_save),
            onClick = onSave,
            icon = painterResource(R.drawable.ic_check),
            modifier = Modifier.padding(Dimens.ScreenPadding),
        )
    }
}
