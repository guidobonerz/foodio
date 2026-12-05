package de.drazil.foodio.ui.goods

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
    shoppingViewModel: ShoppingViewModel = viewModel(factory = ShoppingViewModel.Factory),
    pantryViewModel: PantryViewModel = viewModel(factory = PantryViewModel.Factory),
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_SHOPPING) }
    val shoppingState by shoppingViewModel.uiState.collectAsStateWithLifecycle()
    val pantryItems by pantryViewModel.items.collectAsStateWithLifecycle()
    val snackbar = rememberSnackbarHostState()
    var confirmClear by remember { mutableStateOf(false) }
    var showBluetoothSend by remember { mutableStateOf(false) }

    FoodioScaffold(
        title = stringResource(R.string.goods_title),
        snackbarHostState = snackbar,
        actions = {
            // Offene Einkaufsliste per Bluetooth an ein anderes Gerät senden.
            if (selectedTab == TAB_SHOPPING && shoppingState.openItems.isNotEmpty()) {
                IconButton(onClick = { showBluetoothSend = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_bluetooth),
                        contentDescription = stringResource(R.string.action_share_list_bluetooth),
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
