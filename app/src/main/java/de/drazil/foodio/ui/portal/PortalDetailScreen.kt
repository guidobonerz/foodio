package de.drazil.foodio.ui.portal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import de.drazil.foodio.R
import de.drazil.foodio.data.remote.RemoteRecipe
import de.drazil.foodio.ui.common.formatQuantity
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.PrimaryButton
import de.drazil.foodio.ui.components.SectionHeader
import de.drazil.foodio.ui.theme.Dimens

/** Vorschau eines Portal-Rezepts mit Button zum Import in die Rezeptverwaltung. */
@Composable
fun PortalDetailScreen(
    sourceId: String,
    recipeId: String,
    onBack: () -> Unit,
    onImported: (Long) -> Unit,
    viewModel: PortalViewModel = viewModel(factory = PortalViewModel.Factory),
) {
    val state by viewModel.detail.collectAsStateWithLifecycle()

    LaunchedEffect(sourceId, recipeId) { viewModel.loadDetail(sourceId, recipeId) }

    val title = state.recipe?.title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.portal_title)
    FoodioScaffold(
        title = title,
        onBack = onBack,
        // „Übernehmen"-Button dauerhaft im Footer, sobald das Rezept geladen ist.
        bottomBar = {
            if (state.recipe != null) {
                ImportBar(
                    importing = state.importing,
                    error = state.error,
                    onImport = { viewModel.import(onImported) },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))

                state.recipe == null -> Text(
                    text = state.error ?: stringResource(R.string.portal_error_network),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center).padding(Dimens.SectionGap),
                )

                else -> PreviewContent(recipe = state.recipe!!)
            }
        }
    }
}

/** Fester Footer mit dem Import-Button (immer sichtbar), optional mit Fehlertext. */
@Composable
private fun ImportBar(importing: Boolean, error: String?, onImport: () -> Unit) {
    Surface(shadowElevation = 8.dp) {
        Column(Modifier.fillMaxWidth().padding(Dimens.ScreenPadding)) {
            if (error != null) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = Dimens.SmallGap),
                )
            }
            PrimaryButton(
                text = stringResource(R.string.portal_action_import),
                onClick = onImport,
                enabled = !importing,
                icon = painterResource(R.drawable.ic_add),
            )
        }
    }
}

@Composable
private fun PreviewContent(recipe: RemoteRecipe) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPadding),
    ) {
        if (recipe.imageUrl != null) {
            AsyncImage(
                model = recipe.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(Dimens.SmallGap))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }

        Text(
            text = stringResource(R.string.recipe_base_servings, recipe.servings),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Dimens.SmallGap),
        )
        if (!recipe.difficulty.isNullOrBlank()) {
            Text(
                text = stringResource(R.string.recipe_meta, stringResource(R.string.recipe_difficulty), recipe.difficulty!!),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!recipe.prepTime.isNullOrBlank()) {
            Text(
                text = stringResource(R.string.recipe_meta, stringResource(R.string.recipe_prep_time), recipe.prepTime!!),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Nährwerte sind bereits selbsterklärend („Kalorien: 250 kcal · …").
        if (!recipe.nutrition.isNullOrBlank()) {
            Text(
                text = recipe.nutrition!!,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionHeader(
            text = stringResource(R.string.section_ingredients),
            modifier = Modifier.padding(top = Dimens.SmallGap),
        )
        if (recipe.ingredients.isEmpty() && recipe.stages.isEmpty()) {
            Text(
                text = stringResource(R.string.recipe_no_ingredients),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            recipe.ingredients.forEach { IngredientLine(it) }
        }

        // Abgeleitete Etappen: gruppierte Zutaten und – falls erkannt – ihre Schritte.
        recipe.stages.forEach { stage ->
            SectionHeader(
                text = stage.title,
                modifier = Modifier.padding(top = Dimens.SmallGap),
            )
            stage.ingredients.forEach { IngredientLine(it) }
            if (stage.steps.isNotBlank()) {
                Text(
                    text = stage.steps,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = Dimens.TinyGap),
                )
            }
        }

        SectionHeader(
            text = stringResource(R.string.tab_preparation),
            modifier = Modifier.padding(top = Dimens.SmallGap),
        )
        Text(
            text = recipe.steps.ifBlank { stringResource(R.string.recipe_no_steps) },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun IngredientLine(ing: de.drazil.foodio.data.model.RecipeIngredient) {
    Text(
        text = "${formatQuantity(ing.quantity)} ${stringResource(ing.measurementUnit.labelRes)}  ${ing.name}",
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(vertical = Dimens.TinyGap),
    )
}
