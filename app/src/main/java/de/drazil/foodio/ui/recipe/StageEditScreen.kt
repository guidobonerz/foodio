package de.drazil.foodio.ui.recipe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.material3.RichTextEditor
import de.drazil.foodio.R
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.FoodioTextField
import de.drazil.foodio.ui.components.InsertAmountButton
import de.drazil.foodio.ui.components.PrimaryButton
import de.drazil.foodio.ui.components.RichTextToolbar
import de.drazil.foodio.ui.components.loadSteps
import de.drazil.foodio.ui.theme.Dimens

/**
 * Etappe eines Rezepts anlegen ([stageId] == 0) oder bearbeiten: Titel, optionale
 * Warte-/Ruhezeit und Zubereitungsschritte. Die **Zutaten** der Etappe werden –
 * wie auf Rezept-Ebene – im Rezeptdetail gepflegt.
 */
@Composable
fun StageEditScreen(
    recipeId: Long,
    stageId: Long,
    onDone: () -> Unit,
    viewModel: RecipeViewModel = viewModel(factory = RecipeViewModel.Factory),
) {
    val isNew = stageId == 0L
    var title by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf(false) }
    var duration by remember { mutableStateOf("") }
    val stepsState = rememberRichTextState()
    // Zutatnamen des Rezepts (Rezept-Ebene + Etappen) für die Mengen-Platzhalter.
    var ingredientNames by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(stageId) {
        if (!isNew) {
            viewModel.loadStage(stageId)?.let { s ->
                title = s.title
                duration = s.duration
                stepsState.loadSteps(s.steps)
            }
        }
    }

    LaunchedEffect(recipeId) {
        ingredientNames = viewModel.loadRecipe(recipeId)?.allIngredients
            ?.map { it.name.trim() }?.filter { it.isNotEmpty() }?.distinct().orEmpty()
    }

    val onSave: () -> Unit = {
        if (title.isBlank()) {
            titleError = true
        } else {
            viewModel.addOrUpdateStage(recipeId, stageId, StageInput(title, stepsState.toHtml(), duration))
            onDone()
        }
    }

    FoodioScaffold(
        title = stringResource(if (isNew) R.string.title_new_stage else R.string.title_edit_stage),
        onBack = onDone,
        bottomBar = { StageSaveBar(onSave = onSave) },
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
                label = stringResource(R.string.field_stage_title),
                isError = titleError,
                supportingText = if (titleError) stringResource(R.string.error_stage_title_required) else null,
            )
            FoodioTextField(
                value = duration,
                onValueChange = { duration = it },
                label = stringResource(R.string.field_stage_duration),
                supportingText = stringResource(R.string.field_stage_duration_hint),
            )
            Text(
                text = stringResource(R.string.field_recipe_steps),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

/** Fester Footer mit dem Speichern-Button (wie im Rezept-Editor). */
@Composable
private fun StageSaveBar(onSave: () -> Unit) {
    Surface(shadowElevation = 8.dp) {
        PrimaryButton(
            text = stringResource(R.string.action_save),
            onClick = onSave,
            icon = painterResource(R.drawable.ic_check),
            modifier = Modifier.padding(Dimens.ScreenPadding),
        )
    }
}
