package de.drazil.foodio.ui.recipe

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import de.drazil.foodio.R
import de.drazil.foodio.ui.components.ActionsSheet
import de.drazil.foodio.ui.components.DeleteConfirmSheet
import de.drazil.foodio.ui.components.SheetAction
import de.drazil.foodio.ui.components.deleteConfirmMessage
import de.drazil.foodio.ui.components.EmptyState
import de.drazil.foodio.ui.components.FoodioFab
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.RowIconButton
import de.drazil.foodio.ui.components.SettingsMenuAction
import de.drazil.foodio.ui.components.rememberSnackbarHostState
import de.drazil.foodio.ui.share.BluetoothSendSheet
import de.drazil.foodio.ui.share.ShareContent
import de.drazil.foodio.ui.theme.BrandBlue
import de.drazil.foodio.ui.theme.BrandRed
import de.drazil.foodio.ui.theme.BrandYellow
import de.drazil.foodio.ui.theme.Dimens
import de.drazil.foodio.util.ImageStore
import de.drazil.foodio.util.QrCodes
import kotlinx.coroutines.launch

/** Rezeptliste mit Bild-Thumbnail, JSON-Export/Import (vormals RecipeListFragment). */
@Composable
fun RecipeListScreen(
    onAddRecipe: () -> Unit,
    onOpenRecipe: (Long) -> Unit,
    onEditRecipe: (Long) -> Unit,
    onScanQr: () -> Unit,
    scannedQr: String?,
    onScannedQrConsumed: () -> Unit,
    viewModel: RecipeViewModel = viewModel(factory = RecipeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbar = rememberSnackbarHostState()
    var pendingDelete by remember { mutableStateOf<RecipeRowUi?>(null) }
    var qrRecipe by remember { mutableStateOf<RecipeRowUi?>(null) }
    var ratingRecipe by remember { mutableStateOf<RecipeRowUi?>(null) }
    // Rezept, das gerade per Bluetooth gesendet werden soll.
    var bluetoothRecipe by remember { mutableStateOf<RecipeRowUi?>(null) }
    // Rezept, dessen Aktions-Sheet (Drei-Punkte-Menü) gerade offen ist.
    var actionsRecipe by remember { mutableStateOf<RecipeRowUi?>(null) }

    // JSON-Export: Speicherort wählen, dann serialisiertes JSON hineinschreiben.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) scope.launch {
            val json = viewModel.exportJson(System.currentTimeMillis())
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            }.isSuccess
            snackbar.showSnackbar(resources.getString(if (ok) R.string.export_done else R.string.import_error))
        }
    }

    // QR-Import: Das Scanner-Panel reicht den gescannten Inhalt über
    // [scannedQr] herein; JSON importieren (Merge), dann das Ergebnis quittieren.
    LaunchedEffect(scannedQr) {
        val content = scannedQr ?: return@LaunchedEffect
        val r = runCatching { viewModel.importJson(content) }.getOrNull()
        snackbar.showSnackbar(
            when {
                r == null -> resources.getString(R.string.import_error)
                r.skipped > 0 -> resources.getString(R.string.import_done_skipped, r.imported, r.skipped)
                else -> resources.getString(R.string.import_done, r.imported)
            },
        )
        onScannedQrConsumed()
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
                    result == null -> resources.getString(R.string.import_error)
                    result.skipped > 0 ->
                        resources.getString(R.string.import_done_skipped, result.imported, result.skipped)
                    else -> resources.getString(R.string.import_done, result.imported)
                },
            )
        }
    }

    FoodioScaffold(
        title = stringResource(R.string.recipes_title),
        snackbarHostState = snackbar,
        actions = {
            IconButton(onClick = onScanQr) {
                Icon(painterResource(R.drawable.ic_qr_code_scanner), stringResource(R.string.action_scan_qr))
            }
            IconButton(onClick = { importLauncher.launch(arrayOf("application/json")) }) {
                Icon(painterResource(R.drawable.ic_file_upload), stringResource(R.string.action_import_recipes))
            }
            IconButton(onClick = { exportLauncher.launch("foodio-rezepte.json") }) {
                Icon(painterResource(R.drawable.ic_file_download), stringResource(R.string.action_export_recipes))
            }
            SettingsMenuAction()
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
                        onShowActions = { actionsRecipe = recipe },
                    )
                }
            }
        }
    }

    DeleteConfirmSheet(
        pending = pendingDelete,
        message = { deleteConfirmMessage(it.title.ifBlank { stringResource(R.string.recipe_unnamed) }) },
        onConfirm = { viewModel.deleteRecipe(it.id); pendingDelete = null },
        onDismiss = { pendingDelete = null },
    )

    actionsRecipe?.let { recipe ->
        val copySuffix = stringResource(R.string.recipe_copy_suffix)
        val duplicatedMsg = stringResource(R.string.recipe_duplicated)
        RecipeActionsSheet(
            recipe = recipe,
            onDismiss = { actionsRecipe = null },
            onEdit = { onEditRecipe(recipe.id); actionsRecipe = null },
            onDuplicate = {
                viewModel.duplicateRecipe(context, recipe.id, copySuffix)
                scope.launch { snackbar.showSnackbar(duplicatedMsg) }
                actionsRecipe = null
            },
            onRate = { ratingRecipe = recipe; actionsRecipe = null },
            onShowQr = { qrRecipe = recipe; actionsRecipe = null },
            onSendBluetooth = { bluetoothRecipe = recipe; actionsRecipe = null },
            onDelete = { pendingDelete = recipe; actionsRecipe = null },
        )
    }

    qrRecipe?.let { recipe ->
        RecipeQrSheet(recipe = recipe, viewModel = viewModel, onDismiss = { qrRecipe = null })
    }

    bluetoothRecipe?.let { recipe ->
        BluetoothSendSheet(
            content = ShareContent.Recipe(recipe.id, recipe.title),
            onDismiss = { bluetoothRecipe = null },
        )
    }

    ratingRecipe?.let { recipe ->
        RatingSheet(
            recipe = recipe,
            onRate = { stars -> viewModel.setRating(recipe.id, stars) },
            onDismiss = { ratingRecipe = null },
        )
    }
}

/**
 * Bottom-Sheet zur lokalen Bewertung eines Rezepts: fünf antippbare Sterne,
 * optional „Bewertung entfernen". Jeder Stern-Tipp speichert sofort, das
 * Sheet bleibt aber offen (Korrektur möglich) und wird über den
 * Schließen-Button oder Wischen beendet. Die Bewertung ist rein lokal und
 * wird beim Portal-Import bewusst nicht vorbelegt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RatingSheet(recipe: RecipeRowUi, onRate: (Int) -> Unit, onDismiss: () -> Unit) {
    // Lokale Kopie der Bewertung, damit die Sterne sofort reagieren – das
    // übergebene [recipe] ist ein Schnappschuss und ändert sich nicht mit.
    var current by remember(recipe.id) { mutableStateOf(recipe.rating) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = Dimens.SectionGap),
        ) {
            Text(
                text = recipe.title.ifBlank { stringResource(R.string.recipe_unnamed) },
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(Dimens.SmallGap))
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.rating_dialog_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Dimens.SmallGap))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    for (star in 1..5) {
                        IconButton(onClick = { current = star; onRate(star) }) {
                            Icon(
                                painter = painterResource(
                                    if (star <= current) R.drawable.ic_star else R.drawable.ic_star_outline,
                                ),
                                contentDescription = stringResource(R.string.rating_star_desc, star),
                                tint = BrandYellow,
                            )
                        }
                    }
                    // Rotes Kreuz rechts neben den Sternen: Bewertung entfernen.
                    IconButton(onClick = { current = 0; onRate(0) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.action_remove_rating),
                            tint = BrandRed,
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
            }
        }
    }
}

/** Zustände der QR-Erzeugung (laden / fertig / zu groß). */
private sealed interface QrState {
    data object Loading : QrState
    data class Ready(val bitmap: Bitmap) : QrState
    data object TooLarge : QrState
}

/** Bottom-Sheet mit dem QR-Code eines Rezepts (kompaktes JSON) zum Übertragen auf ein anderes Gerät. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipeQrSheet(recipe: RecipeRowUi, viewModel: RecipeViewModel, onDismiss: () -> Unit) {
    val qr by produceState<QrState>(initialValue = QrState.Loading, recipe.id) {
        val json = viewModel.exportRecipeJson(recipe.id, 0L)
        val bitmap = json?.let { QrCodes.encode(it) }
        value = if (bitmap != null) QrState.Ready(bitmap) else QrState.TooLarge
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = Dimens.SectionGap),
        ) {
            Text(
                text = recipe.title.ifBlank { stringResource(R.string.recipe_unnamed) },
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(Dimens.SmallGap))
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
            }
        }
    }
}

@Composable
private fun RecipeRow(
    recipe: RecipeRowUi,
    onClick: () -> Unit,
    onShowActions: () -> Unit,
) {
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
                    model = ImageStore.resolve(context, recipe.imagePath),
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
        }
        // Alle Aktionen stecken hinter dem Drei-Punkte-Menü (Aktions-Sheet).
        RowIconButton(painterResource(R.drawable.ic_more_vert), stringResource(R.string.action_more), BrandBlue, onShowActions)
    }
}

/**
 * Modal-Bottom-Sheet mit den Aktionen eines Rezepts (vorher einzelne Icons in
 * der Listenzeile): Bearbeiten, Duplizieren, Bewerten, QR-Übertragung,
 * Senden per Bluetooth, Löschen.
 */
@Composable
private fun RecipeActionsSheet(
    recipe: RecipeRowUi,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onRate: () -> Unit,
    onShowQr: () -> Unit,
    onSendBluetooth: () -> Unit,
    onDelete: () -> Unit,
) {
    ActionsSheet(
        title = recipe.title.ifBlank { stringResource(R.string.recipe_unnamed) },
        onDismiss = onDismiss,
    ) {
        SheetAction(
            icon = painterResource(R.drawable.ic_edit),
            label = stringResource(R.string.action_edit),
            tint = BrandBlue,
            onClick = onEdit,
        )
        SheetAction(
            icon = painterResource(R.drawable.ic_content_copy),
            label = stringResource(R.string.action_duplicate),
            tint = BrandBlue,
            onClick = onDuplicate,
        )
        SheetAction(
            icon = painterResource(if (recipe.rating > 0) R.drawable.ic_star else R.drawable.ic_star_outline),
            label = stringResource(R.string.action_rate),
            tint = BrandYellow,
            onClick = onRate,
        )
        SheetAction(
            icon = painterResource(R.drawable.ic_qr_code),
            label = stringResource(R.string.action_show_qr),
            tint = BrandBlue,
            onClick = onShowQr,
        )
        SheetAction(
            icon = painterResource(R.drawable.ic_bluetooth),
            label = stringResource(R.string.action_send_bluetooth),
            tint = BrandBlue,
            onClick = onSendBluetooth,
        )
        SheetAction(
            icon = painterResource(R.drawable.ic_delete),
            label = stringResource(R.string.action_delete),
            tint = BrandRed,
            onClick = onDelete,
        )
    }
}
