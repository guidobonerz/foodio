package de.drazil.foodio.ui.recipe

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.content.Context
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.material3.RichText
import de.drazil.foodio.R
import de.drazil.foodio.data.model.RecipeIngredient
import de.drazil.foodio.ui.common.formatQuantity
import de.drazil.foodio.ui.components.loadSteps
import de.drazil.foodio.ui.components.DeleteConfirmDialog
import de.drazil.foodio.ui.components.deleteConfirmMessage
import de.drazil.foodio.ui.components.FoodioFab
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.RowIconButton
import de.drazil.foodio.ui.components.rememberSnackbarHostState
import de.drazil.foodio.ui.theme.BrandBlue
import de.drazil.foodio.ui.theme.BrandOrange
import de.drazil.foodio.ui.theme.BrandRed
import de.drazil.foodio.ui.theme.Dimens
import de.drazil.foodio.util.RecipePrinter

/** Rezeptdetail mit Portionswahl und Zutaten-Übernahme (vormals RecipeDetailFragment). */
@Composable
fun RecipeDetailScreen(
    recipeId: Long,
    onBack: () -> Unit,
    onEditRecipe: (Long) -> Unit,
    onAddIngredient: (recipeId: Long, stageId: Long) -> Unit,
    onEditIngredient: (recipeId: Long, stageId: Long, index: Int) -> Unit,
    onAddStage: (recipeId: Long) -> Unit,
    onEditStage: (recipeId: Long, stageId: Long) -> Unit,
    onTransfer: (recipeId: Long, portions: Int) -> Unit,
    transferDone: Boolean,
    onTransferDoneConsumed: () -> Unit,
    viewModel: RecipeViewModel = viewModel(factory = RecipeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val revision by viewModel.revision.collectAsStateWithLifecycle()
    var detail by remember { mutableStateOf<RecipeDetail?>(null) }
    var portions by remember { mutableIntStateOf(1) }
    var firstLoad by remember { mutableStateOf(true) }
    var tab by remember { mutableIntStateOf(0) }
    val snackbar = rememberSnackbarHostState()
    val context = LocalContext.current
    // Löschbestätigungen: Zutat (stageId zu index) bzw. Etappe (stageId).
    var pendingIngredient by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    var pendingStage by remember { mutableStateOf<Long?>(null) }

    // Neu laden bei externen Datenänderungen (state.recipes) UND nach im Screen
    // ausgeführten Aktionen wie Etappe/Zutat löschen ([revision]).
    LaunchedEffect(recipeId, state.recipes, revision) {
        val loaded = viewModel.loadRecipe(recipeId)
        detail = loaded
        if (loaded != null && firstLoad) {
            portions = loaded.recipe.servings.coerceAtLeast(1)
            firstLoad = false
        }
    }

    val transferMsg = stringResource(R.string.transfer_done_generic)
    LaunchedEffect(transferDone) {
        if (transferDone) {
            snackbar.showSnackbar(transferMsg)
            onTransferDoneConsumed()
        }
    }

    val d = detail
    val hasIngredients = d?.allIngredients?.isNotEmpty() == true
    val title = d?.recipe?.title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.recipe_unnamed)

    FoodioScaffold(
        title = title,
        onBack = onBack,
        snackbarHostState = snackbar,
        actions = {
            if (d != null) {
                val jobName = d.recipe.title.ifBlank { stringResource(R.string.recipe_unnamed) }
                IconButton(onClick = { RecipePrinter.print(context, jobName, buildRecipeHtml(context, d)) }) {
                    Icon(painterResource(R.drawable.ic_print), stringResource(R.string.action_print))
                }
            }
            IconButton(onClick = { onEditRecipe(recipeId) }) {
                Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.action_edit))
            }
        },
        floatingActionButton = {
            if (tab == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (hasIngredients) {
                        FoodioFab(
                            onClick = { onTransfer(recipeId, portions) },
                            icon = painterResource(R.drawable.ic_add_shopping_cart),
                            contentDescription = stringResource(R.string.action_transfer_to_list),
                        )
                    }
                    FoodioFab(
                        onClick = { onAddIngredient(recipeId, 0L) },
                        icon = painterResource(R.drawable.ic_add),
                        contentDescription = stringResource(R.string.action_add_ingredient),
                    )
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.tab_recipe)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.tab_preparation)) })
            }
            if (d == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (tab == 0) {
                RecipeTab(
                    detail = d,
                    portions = portions,
                    onMinus = { portions = (portions - 1).coerceAtLeast(1) },
                    onPlus = { portions += 1 },
                    onEditIngredient = { stageId, index -> onEditIngredient(recipeId, stageId, index) },
                    onDeleteIngredient = { stageId, index -> pendingIngredient = stageId to index },
                    onAddIngredientToStage = { stageId -> onAddIngredient(recipeId, stageId) },
                    onAddStage = { onAddStage(recipeId) },
                    onEditStage = { stageId -> onEditStage(recipeId, stageId) },
                    onDeleteStage = { stageId -> pendingStage = stageId },
                    onMoveStage = { stageId, up -> viewModel.moveStage(recipeId, stageId, up) },
                )
            } else {
                PreparationTab(d)
            }
        }
    }

    DeleteConfirmDialog(
        pending = pendingIngredient,
        message = { (stageId, index) ->
            val name = ingredientNameAt(detail, stageId, index).ifBlank { stringResource(R.string.field_ingredient_name) }
            deleteConfirmMessage(name)
        },
        onConfirm = { (stageId, index) ->
            viewModel.deleteIngredientAt(recipeId, stageId, index)
            pendingIngredient = null
        },
        onDismiss = { pendingIngredient = null },
    )

    DeleteConfirmDialog(
        pending = pendingStage,
        message = { stageId ->
            val title = detail?.stages?.firstOrNull { it.stage.id == stageId }?.stage?.title
                ?.ifBlank { stringResource(R.string.stage_unnamed) } ?: stringResource(R.string.stage_unnamed)
            deleteConfirmMessage(title)
        },
        onConfirm = { stageId ->
            viewModel.deleteStage(recipeId, stageId)
            pendingStage = null
        },
        onDismiss = { pendingStage = null },
    )
}

/** Name der Zutat an [index] im Abschnitt [stageId] (0 = Rezept-Ebene) oder leer. */
private fun ingredientNameAt(detail: RecipeDetail?, stageId: Long, index: Int): String {
    val list = if (stageId == 0L) {
        detail?.ingredients
    } else {
        detail?.stages?.firstOrNull { it.stage.id == stageId }?.ingredients
    }
    return list?.getOrNull(index)?.name.orEmpty()
}

@Composable
private fun RecipeTab(
    detail: RecipeDetail,
    portions: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onEditIngredient: (stageId: Long, index: Int) -> Unit,
    onDeleteIngredient: (stageId: Long, index: Int) -> Unit,
    onAddIngredientToStage: (stageId: Long) -> Unit,
    onAddStage: () -> Unit,
    onEditStage: (stageId: Long) -> Unit,
    onDeleteStage: (stageId: Long) -> Unit,
    onMoveStage: (stageId: Long, up: Boolean) -> Unit,
) {
    val base = detail.recipe.servings.coerceAtLeast(1)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPadding),
    ) {
        // Portionswähler
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.recipe_portions_label),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onMinus, enabled = portions > 1) {
                Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.action_decrease))
            }
            Text(
                text = portions.toString(),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = Dimens.SmallGap),
            )
            FilledIconButton(
                onClick = onPlus,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = BrandBlue,
                    contentColor = BrandOrange,
                ),
            ) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.action_increase))
            }
        }
        if (portions != base) {
            Text(
                text = stringResource(R.string.recipe_base_servings, base),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        RecipeMeta(difficulty = detail.recipe.difficulty, prepTime = detail.recipe.prepTime)

        detail.recipe.sourceUrl?.takeIf { it.isNotBlank() }?.let { url ->
            val uriHandler = LocalUriHandler.current
            Text(
                text = stringResource(R.string.recipe_open_source),
                style = MaterialTheme.typography.labelLarge,
                color = BrandBlue,
                modifier = Modifier
                    .padding(top = Dimens.SmallGap)
                    .clickable { runCatching { uriHandler.openUri(url) } },
            )
        }

        // Zutaten auf Rezept-Ebene
        if (detail.ingredients.isEmpty() && detail.stages.isEmpty()) {
            Text(
                text = stringResource(R.string.recipe_no_ingredients),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Dimens.SmallGap),
            )
        } else {
            detail.ingredients.forEachIndexed { index, ing ->
                IngredientRow(
                    scaled = ing.scaledTo(base, portions),
                    original = ing,
                    onEdit = { onEditIngredient(0L, index) },
                    onDelete = { onDeleteIngredient(0L, index) },
                )
            }
        }

        // Etappen mit eigenen Zutaten
        detail.stages.forEachIndexed { i, sw ->
            StageSection(
                stage = sw.stage,
                ingredients = sw.ingredients,
                base = base,
                portions = portions,
                canMoveUp = i > 0,
                canMoveDown = i < detail.stages.size - 1,
                onMoveUp = { onMoveStage(sw.stage.id, true) },
                onMoveDown = { onMoveStage(sw.stage.id, false) },
                onEditIngredient = { index -> onEditIngredient(sw.stage.id, index) },
                onDeleteIngredient = { index -> onDeleteIngredient(sw.stage.id, index) },
                onAddIngredient = { onAddIngredientToStage(sw.stage.id) },
                onEdit = { onEditStage(sw.stage.id) },
                onDelete = { onDeleteStage(sw.stage.id) },
            )
        }

        TextButton(
            onClick = onAddStage,
            modifier = Modifier.padding(top = Dimens.SmallGap),
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null)
            Spacer(Modifier.width(Dimens.SmallGap))
            Text(stringResource(R.string.action_add_stage))
        }
    }
}

/** Eine Zutatenzeile (skalierte Menge + optionaler Zustand/Alternativen) mit Bearbeiten/Löschen. */
@Composable
private fun IngredientRow(
    scaled: RecipeIngredient,
    original: RecipeIngredient,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = Dimens.SmallGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            val cond = scaled.conditionList
                .takeIf { it.isNotEmpty() }?.joinToString(", ") { it.label }?.let { " ($it)" } ?: ""
            // Gebinde-Inhalt (z. B. „à 0,75 Liter") skaliert nicht mit den
            // Portionen – er beschreibt das einzelne Gebinde.
            val content = original.contentQuantity?.let { cq ->
                " " + stringResource(
                    R.string.content_per_unit_label,
                    formatQuantity(cq),
                    original.contentMeasurementUnit?.label.orEmpty(),
                )
            }.orEmpty()
            Text(
                text = "${formatQuantity(scaled.quantity)} ${scaled.measurementUnit.label}$content  ${scaled.name}$cond",
                style = MaterialTheme.typography.bodyLarge,
            )
            if (original.alternativeNames.isNotEmpty()) {
                Text(
                    text = stringResource(
                        R.string.recipe_alternatives_label,
                        original.alternativeNames.joinToString(", "),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        RowIconButton(
            icon = painterResource(R.drawable.ic_edit),
            contentDescription = stringResource(R.string.action_edit),
            tint = BrandBlue,
            onClick = onEdit,
        )
        RowIconButton(
            icon = painterResource(R.drawable.ic_delete),
            contentDescription = stringResource(R.string.action_delete),
            tint = BrandRed,
            onClick = onDelete,
        )
    }
}

/** Ein Etappen-Abschnitt im Zutaten-Tab: Titel/Dauer, eigene Zutaten, Aktionen. */
@Composable
private fun StageSection(
    stage: de.drazil.foodio.data.model.RecipeStage,
    ingredients: List<RecipeIngredient>,
    base: Int,
    portions: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEditIngredient: (index: Int) -> Unit,
    onDeleteIngredient: (index: Int) -> Unit,
    onAddIngredient: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    HorizontalDivider(Modifier.padding(top = Dimens.FieldGap, bottom = Dimens.TinyGap))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stage.title.ifBlank { stringResource(R.string.stage_unnamed) },
                style = MaterialTheme.typography.titleMedium,
                color = BrandBlue,
            )
            if (!stage.duration.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.stage_duration_label, stage.duration!!),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (canMoveUp) {
            RowIconButton(
                icon = painterResource(R.drawable.ic_arrow_upward),
                contentDescription = stringResource(R.string.action_move_up),
                tint = BrandBlue,
                onClick = onMoveUp,
            )
        }
        if (canMoveDown) {
            RowIconButton(
                icon = painterResource(R.drawable.ic_arrow_downward),
                contentDescription = stringResource(R.string.action_move_down),
                tint = BrandBlue,
                onClick = onMoveDown,
            )
        }
        RowIconButton(
            icon = painterResource(R.drawable.ic_edit),
            contentDescription = stringResource(R.string.action_edit),
            tint = BrandBlue,
            onClick = onEdit,
        )
        RowIconButton(
            icon = painterResource(R.drawable.ic_delete),
            contentDescription = stringResource(R.string.action_delete),
            tint = BrandRed,
            onClick = onDelete,
        )
    }
    ingredients.forEachIndexed { index, ing ->
        IngredientRow(
            scaled = ing.scaledTo(base, portions),
            original = ing,
            onEdit = { onEditIngredient(index) },
            onDelete = { onDeleteIngredient(index) },
        )
    }
    TextButton(onClick = onAddIngredient, modifier = Modifier.padding(top = Dimens.TinyGap)) {
        Icon(painterResource(R.drawable.ic_add), contentDescription = null)
        Spacer(Modifier.width(Dimens.SmallGap))
        Text(stringResource(R.string.action_add_ingredient))
    }
}

/** Baut die Druck-/PDF-Darstellung eines Rezepts als HTML (für [RecipePrinter]). */
private fun buildRecipeHtml(context: Context, detail: RecipeDetail): String {
    val r = detail.recipe
    fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    val meta = buildList {
        add("${context.getString(R.string.recipe_portions_label)}: ${r.servings}")
        if (!r.difficulty.isNullOrBlank()) add("${context.getString(R.string.recipe_difficulty)}: ${esc(r.difficulty!!)}")
        if (!r.prepTime.isNullOrBlank()) add("${context.getString(R.string.recipe_prep_time)}: ${esc(r.prepTime!!)}")
    }.joinToString(" · ")

    val ingredients = detail.ingredients.joinToString("") { ing ->
        "<li>${esc(formatQuantity(ing.quantity))} ${esc(ing.measurementUnit.label)} ${esc(ing.name)}</li>"
    }
    // Zubereitung ist bei bearbeiteten Rezepten HTML, sonst Klartext mit Zeilenumbrüchen.
    fun stepsToHtml(s: String) = if (s.contains('<') && s.contains('>')) s else esc(s).replace("\n", "<br>")
    val stepsHtml = stepsToHtml(r.steps)

    // Etappen: je Etappe Überschrift (Titel + Dauer), eigene Zutaten und Schritte.
    val stagesHtml = detail.stages.joinToString("") { sw ->
        val s = sw.stage
        val dur = if (!s.duration.isNullOrBlank()) " <span class=\"meta\">(${esc(s.duration!!)})</span>" else ""
        val stIngredients = sw.ingredients.joinToString("") {
            "<li>${esc(formatQuantity(it.quantity))} ${esc(it.measurementUnit.label)} ${esc(it.name)}</li>"
        }
        buildString {
            append("<h2>${esc(s.title.ifBlank { context.getString(R.string.stage_unnamed) })}$dur</h2>")
            if (stIngredients.isNotEmpty()) append("<ul>$stIngredients</ul>")
            if (s.steps.isNotBlank()) append("<div>${stepsToHtml(s.steps)}</div>")
        }
    }

    return """
        <!DOCTYPE html><html><head><meta charset="utf-8">
        <style>
            body { font-family: sans-serif; padding: 24px; color: #222; }
            h1 { font-size: 22px; margin: 0 0 4px; }
            .meta { color: #666; margin: 0 0 16px; }
            h2 { font-size: 16px; margin: 20px 0 6px; }
            ul { margin: 0; padding-left: 20px; }
            li { margin: 3px 0; }
        </style></head><body>
        <h1>${esc(r.title.ifBlank { context.getString(R.string.recipe_unnamed) })}</h1>
        <p class="meta">$meta</p>
        ${r.sourceUrl?.takeIf { it.isNotBlank() }?.let { "<p class=\"meta\"><a href=\"${esc(it)}\">${esc(it)}</a></p>" } ?: ""}
        <h2>${context.getString(R.string.section_ingredients)}</h2>
        <ul>$ingredients</ul>
        <h2>${context.getString(R.string.tab_preparation)}</h2>
        <div>$stepsHtml</div>
        $stagesHtml
        </body></html>
    """.trimIndent()
}

/** Zeigt optionale Zusatzangaben (Schwierigkeit, Zubereitungszeit), falls vorhanden. */
@Composable
private fun RecipeMeta(difficulty: String?, prepTime: String?) {
    if (difficulty.isNullOrBlank() && prepTime.isNullOrBlank()) return
    Column(Modifier.padding(top = Dimens.SmallGap)) {
        if (!difficulty.isNullOrBlank()) {
            Text(
                text = stringResource(R.string.recipe_meta, stringResource(R.string.recipe_difficulty), difficulty),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!prepTime.isNullOrBlank()) {
            Text(
                text = stringResource(R.string.recipe_meta, stringResource(R.string.recipe_prep_time), prepTime),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PreparationTab(detail: RecipeDetail) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPadding),
    ) {
        val steps = detail.recipe.steps
        val hasRecipeSteps = steps.isNotBlank()
        if (hasRecipeSteps) {
            // Zubereitung als formatierten Rich-Text rendern (HTML bzw. Klartext).
            val richState = rememberRichTextState()
            LaunchedEffect(steps) { richState.loadSteps(steps) }
            RichText(state = richState)
        }
        // Zubereitungsschritte je Etappe (in Reihenfolge).
        detail.stages.forEach { sw ->
            key(sw.stage.id) { StageSteps(sw.stage) }
        }
        if (!hasRecipeSteps && detail.stages.isEmpty()) {
            Text(
                text = stringResource(R.string.recipe_no_steps),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Titel/Dauer einer Etappe plus ihre Zubereitungsschritte (Rich-Text). */
@Composable
private fun StageSteps(stage: de.drazil.foodio.data.model.RecipeStage) {
    Column(Modifier.padding(top = Dimens.FieldGap)) {
        Text(
            text = stage.title.ifBlank { stringResource(R.string.stage_unnamed) },
            style = MaterialTheme.typography.titleMedium,
            color = BrandBlue,
        )
        if (!stage.duration.isNullOrBlank()) {
            Text(
                text = stringResource(R.string.stage_duration_label, stage.duration!!),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Dimens.TinyGap),
            )
        }
        if (stage.steps.isNotBlank()) {
            val rich = rememberRichTextState()
            LaunchedEffect(stage.steps) { rich.loadSteps(stage.steps) }
            RichText(state = rich)
        }
    }
}
