package de.drazil.foodio.ui.recipe

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import de.drazil.foodio.PortraitCaptureActivity
import de.drazil.foodio.R
import de.drazil.foodio.data.model.Recipe
import de.drazil.foodio.data.remote.HtmlText
import de.drazil.foodio.ui.components.DeleteConfirmDialog
import de.drazil.foodio.ui.components.EmptyState
import de.drazil.foodio.ui.components.FoodioFab
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.RowIconButton
import de.drazil.foodio.ui.components.rememberSnackbarHostState
import de.drazil.foodio.ui.theme.BrandBlue
import de.drazil.foodio.ui.theme.BrandRed
import de.drazil.foodio.ui.theme.Dimens
import de.drazil.foodio.util.ImageStore
import de.drazil.foodio.util.QrCodes
import kotlinx.coroutines.launch

/** Rezeptliste mit Bild-Thumbnail, JSON-Export/Import (vormals RecipeListFragment). */
@Composable
fun RecipeListScreen(
    onAddRecipe: () -> Unit,
    onOpenRecipe: (Long) -> Unit,
    viewModel: RecipeViewModel = viewModel(factory = RecipeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = rememberSnackbarHostState()
    var pendingDelete by remember { mutableStateOf<Recipe?>(null) }
    var qrRecipe by remember { mutableStateOf<Recipe?>(null) }

    // JSON-Export: Speicherort wählen, dann serialisiertes JSON hineinschreiben.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) scope.launch {
            val json = viewModel.exportJson(System.currentTimeMillis())
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            }.isSuccess
            snackbar.showSnackbar(context.getString(if (ok) R.string.export_done else R.string.import_error))
        }
    }

    // QR-Import: Rezept-QR-Code scannen, JSON-Inhalt importieren (Merge).
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val content = result.contents
        if (content != null) scope.launch {
            val r = runCatching { viewModel.importJson(content) }.getOrNull()
            snackbar.showSnackbar(
                when {
                    r == null -> context.getString(R.string.import_error)
                    r.skipped > 0 -> context.getString(R.string.import_done_skipped, r.imported, r.skipped)
                    else -> context.getString(R.string.import_done, r.imported)
                },
            )
        }
    }

    // JSON-Import: Datei wählen, einlesen, Rezepte anhängen (Merge).
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) scope.launch {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
            }.getOrNull()
            val result = content?.let { runCatching { viewModel.importJson(it) }.getOrNull() }
            snackbar.showSnackbar(
                when {
                    result == null -> context.getString(R.string.import_error)
                    result.skipped > 0 ->
                        context.getString(R.string.import_done_skipped, result.imported, result.skipped)
                    else -> context.getString(R.string.import_done, result.imported)
                },
            )
        }
    }

    FoodioScaffold(
        title = stringResource(R.string.recipes_title),
        snackbarHostState = snackbar,
        actions = {
            IconButton(onClick = {
                scanLauncher.launch(
                    ScanOptions().apply {
                        setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                        setPrompt(context.getString(R.string.scan_qr_prompt))
                        setBeepEnabled(false)
                        // Scanner im Hochformat (die Standard-CaptureActivity
                        // der Bibliothek wäre Querformat).
                        setCaptureActivity(PortraitCaptureActivity::class.java)
                    },
                )
            }) {
                Icon(painterResource(R.drawable.ic_qr_code_scanner), stringResource(R.string.action_scan_qr))
            }
            IconButton(onClick = { importLauncher.launch(arrayOf("application/json")) }) {
                Icon(painterResource(R.drawable.ic_file_upload), stringResource(R.string.action_import_recipes))
            }
            IconButton(onClick = { exportLauncher.launch("foodio-rezepte.json") }) {
                Icon(painterResource(R.drawable.ic_file_download), stringResource(R.string.action_export_recipes))
            }
        },
        floatingActionButton = {
            FoodioFab(
                onClick = onAddRecipe,
                icon = painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.action_add_recipe),
            )
        },
    ) { padding ->
        if (state.isEmpty && !state.loading) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                EmptyState(
                    title = stringResource(R.string.recipes_empty_title),
                    subtitle = stringResource(R.string.recipes_empty_subtitle),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(bottom = Dimens.ListBottomPadding),
            ) {
                items(state.recipes, key = { it.id }) { recipe ->
                    RecipeRow(
                        recipe = recipe,
                        onClick = { onOpenRecipe(recipe.id) },
                        onShowQr = { qrRecipe = recipe },
                        onDelete = { pendingDelete = recipe },
                    )
                }
            }
        }
    }

    DeleteConfirmDialog(
        pending = pendingDelete,
        message = { stringResource(R.string.confirm_delete_named, it.title.ifBlank { stringResource(R.string.recipe_unnamed) }) },
        onConfirm = { viewModel.deleteRecipe(it.id); pendingDelete = null },
        onDismiss = { pendingDelete = null },
    )

    qrRecipe?.let { recipe ->
        RecipeQrDialog(recipe = recipe, viewModel = viewModel, onDismiss = { qrRecipe = null })
    }
}

/** Zustände der QR-Erzeugung (laden / fertig / zu groß). */
private sealed interface QrState {
    data object Loading : QrState
    data class Ready(val bitmap: Bitmap) : QrState
    data object TooLarge : QrState
}

/** Zeigt den QR-Code eines Rezepts (kompaktes JSON) zum Übertragen auf ein anderes Gerät. */
@Composable
private fun RecipeQrDialog(recipe: Recipe, viewModel: RecipeViewModel, onDismiss: () -> Unit) {
    val qr by produceState<QrState>(initialValue = QrState.Loading, recipe.id) {
        val json = viewModel.exportRecipeJson(recipe.id, 0L)
        val bitmap = json?.let { QrCodes.encode(it) }
        value = if (bitmap != null) QrState.Ready(bitmap) else QrState.TooLarge
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
        title = { Text(recipe.title.ifBlank { stringResource(R.string.recipe_unnamed) }) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (val s = qr) {
                    is QrState.Loading -> CircularProgressIndicator()
                    is QrState.Ready -> {
                        Image(
                            bitmap = s.bitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        )
                        Spacer(Modifier.height(Dimens.SmallGap))
                        Text(
                            text = stringResource(R.string.recipe_qr_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is QrState.TooLarge -> Text(
                        text = stringResource(R.string.recipe_qr_too_large),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

@Composable
private fun RecipeRow(recipe: Recipe, onClick: () -> Unit, onShowQr: () -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(Dimens.SmallGap))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (!recipe.imagePath.isNullOrBlank()) {
                AsyncImage(
                    model = ImageStore.resolve(context, recipe.imagePath!!),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Column(Modifier.weight(1f).padding(start = Dimens.FieldGap)) {
            Text(
                text = recipe.title.ifBlank { stringResource(R.string.recipe_unnamed) },
                style = MaterialTheme.typography.bodyLarge,
            )
            if (recipe.steps.isNotBlank()) {
                // Regex-lastiges Klartext-Aufbereiten nur bei geänderten Schritten,
                // nicht bei jeder Recomposition der Zeile.
                val preview = remember(recipe.steps) { HtmlText.stripHtml(recipe.steps) }
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        RowIconButton(painterResource(R.drawable.ic_qr_code), stringResource(R.string.action_show_qr), BrandBlue, onShowQr)
        RowIconButton(painterResource(R.drawable.ic_delete), stringResource(R.string.action_delete), BrandRed, onDelete)
    }
}
