package de.drazil.foodio.ui.goods

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalResources
import de.drazil.foodio.ui.theme.Dimens
import de.drazil.foodio.util.QrCodes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.drazil.foodio.R
import de.drazil.foodio.ui.components.ConfirmSheet
import de.drazil.foodio.ui.components.FoodioFab
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.components.SettingsMenuAction
import de.drazil.foodio.ui.components.rememberSnackbarHostState
import de.drazil.foodio.ui.pantry.PantryTab
import de.drazil.foodio.ui.pantry.PantryViewModel
import de.drazil.foodio.ui.share.BluetoothSendSheet
import de.drazil.foodio.ui.share.ShareContent
import de.drazil.foodio.ui.shopping.ShoppingTab
import de.drazil.foodio.ui.shopping.ShoppingViewModel
import de.drazil.foodio.ui.theme.BrandRed

private const val TAB_SHOPPING = 0
private const val TAB_PANTRY = 1

/**
 * Waren-Modul: vereint Einkaufsliste und Vorrat unter einem Dach, getrennt
 * über zwei Tabs (Einkauf ist der Standard). Top-Bar-Aktionen und FAB folgen
 * dem aktiven Tab; der Barcode-Scan sitzt app-weit in der Bottom-Bar.
 */
@Composable
fun GoodsScreen(
    onAddItem: () -> Unit,
    onEditItem: (Long) -> Unit,
    onAddPantry: () -> Unit,
    onEditPantry: (Long) -> Unit,
    onInventory: () -> Unit,
    onScanListQr: () -> Unit,
    scannedQr: String?,
    onScannedQrConsumed: () -> Unit,
    shoppingViewModel: ShoppingViewModel = viewModel(factory = ShoppingViewModel.Factory),
    pantryViewModel: PantryViewModel = viewModel(factory = PantryViewModel.Factory),
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_SHOPPING) }
    val shoppingState by shoppingViewModel.uiState.collectAsStateWithLifecycle()
    val pantryItems by pantryViewModel.items.collectAsStateWithLifecycle()
    val snackbar = rememberSnackbarHostState()
    // Sortiermodus des Einkauf-Tabs: blendet die Ziehgriffe ein.
    var sortMode by rememberSaveable { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var showBluetoothSend by remember { mutableStateOf(false) }
    var showQr by remember { mutableStateOf(false) }
    val resources = LocalResources.current

    // QR-Import: Das Scanner-Panel reicht den gescannten Inhalt über
    // [scannedQr] herein; Artikel anhängen (Merge), dann quittieren.
    LaunchedEffect(scannedQr) {
        val content = scannedQr ?: return@LaunchedEffect
        selectedTab = TAB_SHOPPING
        val r = runCatching { shoppingViewModel.importShareJson(content) }.getOrNull()
        snackbar.showSnackbar(
            when {
                r == null || r.imported + r.skipped == 0 -> resources.getString(R.string.list_import_error)
                r.skipped > 0 -> resources.getString(R.string.list_import_done_skipped, r.imported, r.skipped)
                else -> resources.getString(R.string.list_import_done, r.imported)
            },
        )
        onScannedQrConsumed()
    }

    FoodioScaffold(
        title = stringResource(R.string.goods_title),
        snackbarHostState = snackbar,
        actions = {
            // Sortieren per Drag-and-drop ein-/ausschalten. Im Sortiermodus immer
            // sichtbar, damit er sich auch bei geschrumpfter Liste beenden lässt.
            if (selectedTab == TAB_SHOPPING && (sortMode || shoppingState.openItems.size > 1)) {
                IconToggleButton(checked = sortMode, onCheckedChange = { sortMode = it }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_swap_vert),
                        contentDescription = stringResource(R.string.action_sort_list),
                    )
                }
            }
            // Offene Einkaufsliste per Bluetooth an ein anderes Gerät senden.
            if (selectedTab == TAB_SHOPPING && shoppingState.openItems.isNotEmpty()) {
                IconButton(onClick = { showBluetoothSend = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_bluetooth),
                        contentDescription = stringResource(R.string.action_share_list_bluetooth),
                    )
                }
            }
            // Offene Einkaufsliste als QR-Code zeigen bzw. eine geteilte scannen.
            if (selectedTab == TAB_SHOPPING && shoppingState.openItems.isNotEmpty()) {
                IconButton(onClick = { showQr = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_qr_code),
                        contentDescription = stringResource(R.string.action_show_list_qr),
                    )
                }
            }
            if (selectedTab == TAB_SHOPPING) {
                IconButton(onClick = onScanListQr) {
                    Icon(
                        painter = painterResource(R.drawable.ic_qr_code_scanner),
                        contentDescription = stringResource(R.string.action_scan_list_qr),
                    )
                }
            }
            if (selectedTab == TAB_SHOPPING && shoppingState.doneItems.isNotEmpty()) {
                IconButton(onClick = { confirmClear = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete_sweep),
                        contentDescription = stringResource(R.string.action_clear_done),
                    )
                }
            }
            if (selectedTab == TAB_PANTRY && pantryItems.isNotEmpty()) {
                IconButton(onClick = onInventory) {
                    Icon(
                        painter = painterResource(R.drawable.ic_checklist),
                        contentDescription = stringResource(R.string.action_inventory),
                    )
                }
            }
            SettingsMenuAction()
        },
        floatingActionButton = {
            FoodioFab(
                onClick = if (selectedTab == TAB_SHOPPING) onAddItem else onAddPantry,
                icon = painterResource(R.drawable.ic_add),
                contentDescription = stringResource(
                    if (selectedTab == TAB_SHOPPING) R.string.action_add_item else R.string.action_add_pantry,
                ),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == TAB_SHOPPING,
                    onClick = { selectedTab = TAB_SHOPPING },
                    text = { Text(stringResource(R.string.nav_shopping)) },
                )
                Tab(
                    selected = selectedTab == TAB_PANTRY,
                    onClick = { selectedTab = TAB_PANTRY },
                    text = { Text(stringResource(R.string.nav_pantry)) },
                )
            }
            when (selectedTab) {
                TAB_SHOPPING -> ShoppingTab(
                    viewModel = shoppingViewModel,
                    onEditItem = onEditItem,
                    sortMode = sortMode,
                    modifier = Modifier.fillMaxSize(),
                )
                else -> PantryTab(
                    viewModel = pantryViewModel,
                    onEdit = onEditPantry,
                    snackbarHostState = snackbar,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    if (showBluetoothSend) {
        BluetoothSendSheet(
            content = ShareContent.ShoppingList,
            onDismiss = { showBluetoothSend = false },
        )
    }

    if (showQr) {
        ShoppingListQrSheet(viewModel = shoppingViewModel, onDismiss = { showQr = false })
    }

    if (confirmClear) {
        ConfirmSheet(
            title = stringResource(R.string.confirm_delete_title),
            onDismiss = { confirmClear = false },
            confirmLabel = stringResource(R.string.action_delete),
            confirmColor = BrandRed,
            onConfirm = { shoppingViewModel.clearDone(); confirmClear = false },
        ) {
            Text(stringResource(R.string.confirm_clear_done))
        }
    }
}

/** Zustände der QR-Erzeugung (laden / fertig / zu groß). */
private sealed interface ListQrState {
    data object Loading : ListQrState
    data class Ready(val bitmap: Bitmap) : ListQrState
    data object TooLarge : ListQrState
}

/**
 * Bottom-Sheet mit dem QR-Code der offenen Einkaufsliste (kompaktes JSON) zum
 * Übertragen auf ein anderes Gerät – das Gegenstück zum Rezept-QR-Code.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShoppingListQrSheet(viewModel: ShoppingViewModel, onDismiss: () -> Unit) {
    val qr by produceState<ListQrState>(initialValue = ListQrState.Loading) {
        val bitmap = viewModel.exportShareJson()?.let { QrCodes.encode(it) }
        value = if (bitmap != null) ListQrState.Ready(bitmap) else ListQrState.TooLarge
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = Dimens.SectionGap),
        ) {
            Text(
                text = stringResource(R.string.bt_shopping_list),
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(Dimens.SmallGap))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (val s = qr) {
                    is ListQrState.Loading -> CircularProgressIndicator()
                    is ListQrState.Ready -> {
                        Image(
                            bitmap = s.bitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        )
                        Spacer(Modifier.height(Dimens.SmallGap))
                        Text(
                            text = stringResource(R.string.list_qr_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is ListQrState.TooLarge -> Text(
                        text = stringResource(R.string.list_qr_too_large),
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
