package de.drazil.foodio.ui

import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import de.drazil.foodio.R
import de.drazil.foodio.data.remote.ScannedProduct
import de.drazil.foodio.data.remote.UpdateCheckState
import de.drazil.foodio.ui.common.formatQuantity
import de.drazil.foodio.ui.components.ConfirmSheet
import de.drazil.foodio.ui.components.ScannedProductSheet
import de.drazil.foodio.ui.components.rememberSnackbarHostState
import de.drazil.foodio.ui.goods.GoodsScreen
import de.drazil.foodio.ui.goods.ItemEditScreen
import de.drazil.foodio.ui.pantry.PantryInventoryScreen
import de.drazil.foodio.ui.pantry.PantryRestockViewModel
import de.drazil.foodio.ui.portal.PortalDetailScreen
import de.drazil.foodio.ui.portal.PortalSearchScreen
import de.drazil.foodio.ui.recipe.IngredientEditScreen
import de.drazil.foodio.ui.recipe.RecipeDetailScreen
import de.drazil.foodio.ui.recipe.RecipeEditScreen
import de.drazil.foodio.ui.recipe.RecipeListScreen
import de.drazil.foodio.ui.recipe.StageEditScreen
import de.drazil.foodio.ui.recipe.TransferScreen
import de.drazil.foodio.ui.scan.ProductBarcodeFormats
import de.drazil.foodio.ui.scan.QrCodeFormats
import de.drazil.foodio.ui.scan.ScanViewModel
import de.drazil.foodio.ui.scan.ScannerScreen
import de.drazil.foodio.ui.settings.AppUpdateViewModel
import kotlinx.coroutines.launch

/** Zentrale Navigationsziele (ersetzt die frühere nav_graph.xml). */
object Dest {
    /** Waren-Modul: Einkaufsliste und Vorrat, getrennt über Tabs. */
    const val GOODS = "goods"
    const val RECIPES = "recipes"
    const val PORTAL = "portal"

    const val ITEM_EDIT = "item_edit/{id}"
    fun itemEdit(id: Long) = "item_edit/$id"

    const val RECIPE_DETAIL = "recipe_detail/{id}"
    fun recipeDetail(id: Long) = "recipe_detail/$id"

    const val RECIPE_EDIT = "recipe_edit/{id}"
    fun recipeEdit(id: Long) = "recipe_edit/$id"

    const val INGREDIENT_EDIT = "ingredient_edit/{recipeId}/{stageId}/{index}"
    fun ingredientEdit(recipeId: Long, stageId: Long, index: Int) = "ingredient_edit/$recipeId/$stageId/$index"

    const val STAGE_EDIT = "stage_edit/{recipeId}/{stageId}"
    fun stageEdit(recipeId: Long, stageId: Long) = "stage_edit/$recipeId/$stageId"

    const val TRANSFER = "transfer/{recipeId}/{portions}"
    fun transfer(recipeId: Long, portions: Int) = "transfer/$recipeId/$portions"

    const val PANTRY_EDIT = "pantry_edit/{id}"
    fun pantryEdit(id: Long) = "pantry_edit/$id"

    const val PANTRY_INVENTORY = "pantry_inventory"

    /** Kamera-Scanner-Panel: Produkt-Barcode (Bottom-Bar) bzw. Rezept-QR-Code. */
    const val SCAN_PRODUCT = "scan_product"
    const val SCAN_QR = "scan_qr"
    const val SCAN_LIST_QR = "scan_list_qr"

    const val PORTAL_DETAIL = "portal_detail/{source}/{id}"
    fun portalDetail(source: String, id: String) = "portal_detail/$source/$id"

    /** Top-Level-Ziele (Auswahl-Pille der Bottom-Bar). */
    val topLevel = setOf(GOODS, RECIPES, PORTAL)

    /**
     * Die Scanner-Panels. Sie sind Aktionen, keine Tab-Inhalte – beim Wechsel in
     * ein Modul werden sie geschlossen, statt im Zustand des verlassenen Tabs
     * mitgesichert zu werden (siehe [FoodioBottomBar]).
     */
    val scanRoutes = setOf(SCAN_PRODUCT, SCAN_QR, SCAN_LIST_QR)

    /**
     * Ziele, über denen die Bottom-Bar sichtbar bleibt: die Top-Level-Module
     * plus die Scanner-Panels (dort ohne Auswahl-Pille, aber weiter erreichbar).
     */
    val withBottomBar = topLevel + scanRoutes
}

@Composable
fun FoodioApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbar = rememberSnackbarHostState()
    val scanViewModel: ScanViewModel = viewModel(factory = ScanViewModel.Factory)

    // Scan-Ergebnis, das im Bestätigungs-Sheet zur Übernahme ansteht.
    var pendingProduct by remember { mutableStateOf<ScannedProduct?>(null) }

    // App-weiter Barcode-Scan (Button in der Bottom-Bar): EAN/UPC im Scanner-
    // Panel scannen, Produkt bei Open Food Facts nachschlagen und alle Details
    // im Sheet zeigen; dort wählt der Nutzer Einkaufswagen oder Vorrat als Ziel.
    val lookupBarcode: (String) -> Unit = { code ->
        scope.launch {
            // Nebenläufig anzeigen und nach der Antwort wieder ausblenden –
            // showSnackbar würde sonst die Suche um die Anzeigedauer verzögern.
            val progress = launch { snackbar.showSnackbar(resources.getString(R.string.barcode_looking_up)) }
            runCatching { scanViewModel.lookupBarcode(code) }
                .also { progress.cancel() }
                .fold(
                    onSuccess = { product ->
                        if (product == null) {
                            snackbar.showSnackbar(resources.getString(R.string.barcode_not_found))
                        } else {
                            pendingProduct = product
                        }
                    },
                    onFailure = { snackbar.showSnackbar(resources.getString(R.string.barcode_lookup_error)) },
                )
        }
    }

    // Update-Prüfung beim App-Start: Gibt es ein neueres GitHub-Release, wird
    // einmalig pro Sitzung ein Hinweis-Dialog gezeigt. Der AppUpdateChecker ist
    // ein Singleton – der „Über Foodio"-Dialog teilt sich denselben Zustand.
    val updateViewModel: AppUpdateViewModel = viewModel(factory = AppUpdateViewModel.Factory)
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    var updatePromptDismissed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { updateViewModel.check() }

    val availableUpdate = updateState as? UpdateCheckState.UpdateAvailable
    if (availableUpdate != null && !updatePromptDismissed) {
        ConfirmSheet(
            title = stringResource(R.string.update_dialog_title),
            onDismiss = { updatePromptDismissed = true },
            confirmLabel = stringResource(R.string.about_update_download),
            onConfirm = {
                updatePromptDismissed = true
                context.startActivity(Intent(Intent.ACTION_VIEW, availableUpdate.url.toUri()))
            },
            dismissLabel = stringResource(R.string.update_later),
        ) {
            Text(stringResource(R.string.about_update_available, availableUpdate.version))
        }
    }

    // App-weite Reaktion auf leer gewordene Vorrat-Einträge (siehe
    // PantryRestockCoordinator): Nachfrage-Dialog bei „Nachfragen" und
    // Snackbar, sobald ein Eintrag auf die Einkaufsliste gesetzt wurde.
    val restockViewModel: PantryRestockViewModel = viewModel(factory = PantryRestockViewModel.Factory)
    val restockPrompt by restockViewModel.pendingPrompt.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        restockViewModel.addedToShoppingList.collect { name ->
            snackbar.showSnackbar(resources.getString(R.string.pantry_zero_added, name))
        }
    }

    restockPrompt?.let { prompt ->
        ConfirmSheet(
            title = stringResource(R.string.pantry_zero_dialog_title),
            onDismiss = { restockViewModel.dismiss() },
            confirmLabel = stringResource(R.string.action_transfer_to_list),
            onConfirm = { restockViewModel.confirm() },
        ) {
            Text(
                stringResource(
                    R.string.pantry_zero_dialog_message,
                    prompt.name,
                    formatQuantity(prompt.quantity),
                    stringResource(prompt.measurementUnit.labelRes),
                ),
            )
        }
    }

    pendingProduct?.let { product ->
        ScannedProductSheet(
            product = product,
            onAddToShopping = {
                scanViewModel.addToShoppingList(product)
                pendingProduct = null
                scope.launch {
                    snackbar.showSnackbar(resources.getString(R.string.scan_added_to_shopping, product.displayName))
                }
            },
            onAddToPantry = {
                scanViewModel.addToPantry(product)
                pendingProduct = null
                scope.launch {
                    snackbar.showSnackbar(resources.getString(R.string.scan_added_to_pantry, product.displayName))
                }
            },
            onDismiss = { pendingProduct = null },
        )
    }

    // Eine einzige, persistente Bottom-Bar auf App-Ebene: Beim Wechsel zwischen
    // Modulen wird nur der NavHost-Inhalt getauscht, die Leiste bleibt stehen
    // und der Auswahl-Indikator gleitet, statt bei jedem Screen neu aufzuflashen.
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (currentRoute in Dest.withBottomBar) {
                FoodioBottomBar(
                    navController = navController,
                    currentRoute = currentRoute,
                    // launchSingleTop: Ein erneuter Tipp auf die Scan-Zelle, während das
                // Panel schon offen ist, legt keinen zweiten Scanner darüber.
                onScan = { navController.navigate(Dest.SCAN_PRODUCT) { launchSingleTop = true } },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Dest.GOODS,
            // Ohne explizite Angabe blendet der NavHost 700 ms lang über –
            // dadurch fühlte sich jeder Modulwechsel träge an. Screens sollen
            // sofort umschalten, daher keinerlei Übergangsanimation.
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
        composable(Dest.GOODS) { entry ->
            // Ergebnis des QR-Scanner-Panels (geteilte Einkaufsliste); wird
            // nach dem Import wieder geleert.
            val scannedQr by entry.savedStateHandle
                .getStateFlow<String?>("scanned_qr", null)
                .collectAsStateWithLifecycle()
            GoodsScreen(
                onAddItem = { navController.navigate(Dest.itemEdit(0L)) },
                onEditItem = { id -> navController.navigate(Dest.itemEdit(id)) },
                onAddPantry = { navController.navigate(Dest.pantryEdit(0L)) },
                onEditPantry = { id -> navController.navigate(Dest.pantryEdit(id)) },
                onInventory = { navController.navigate(Dest.PANTRY_INVENTORY) },
                onScanListQr = { navController.navigate(Dest.SCAN_LIST_QR) },
                scannedQr = scannedQr,
                onScannedQrConsumed = { entry.savedStateHandle["scanned_qr"] = null },
            )
        }
        // Ein gemeinsames Bearbeiten-Panel für beide Tabs des Waren-Moduls;
        // die zwei Routen unterscheiden nur die Ziel-Liste (isPantry).
        composable(Dest.ITEM_EDIT, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            ItemEditScreen(
                itemId = entry.arguments?.getLong("id") ?: 0L,
                isPantry = false,
                onDone = { navController.popBackStack() },
            )
        }

        composable(Dest.RECIPES) { entry ->
            // Ergebnis des QR-Scanner-Panels; wird nach dem Import wieder geleert.
            val scannedQr by entry.savedStateHandle
                .getStateFlow<String?>("scanned_qr", null)
                .collectAsStateWithLifecycle()
            RecipeListScreen(
                onAddRecipe = { navController.navigate(Dest.recipeEdit(0L)) },
                onOpenRecipe = { id -> navController.navigate(Dest.recipeDetail(id)) },
                onEditRecipe = { id -> navController.navigate(Dest.recipeEdit(id)) },
                onScanQr = { navController.navigate(Dest.SCAN_QR) },
                scannedQr = scannedQr,
                onScannedQrConsumed = { entry.savedStateHandle["scanned_qr"] = null },
            )
        }
        composable(Dest.RECIPE_DETAIL, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val transferDone by entry.savedStateHandle
                .getStateFlow("transfer_done", false)
                .collectAsStateWithLifecycle()
            RecipeDetailScreen(
                recipeId = entry.arguments?.getLong("id") ?: 0L,
                onBack = { navController.popBackStack() },
                onEditRecipe = { id -> navController.navigate(Dest.recipeEdit(id)) },
                onAddIngredient = { id, stageId -> navController.navigate(Dest.ingredientEdit(id, stageId, -1)) },
                onEditIngredient = { id, stageId, index -> navController.navigate(Dest.ingredientEdit(id, stageId, index)) },
                onAddStage = { id -> navController.navigate(Dest.stageEdit(id, 0L)) },
                onEditStage = { id, stageId -> navController.navigate(Dest.stageEdit(id, stageId)) },
                onTransfer = { id, portions -> navController.navigate(Dest.transfer(id, portions)) },
                transferDone = transferDone,
                onTransferDoneConsumed = { entry.savedStateHandle["transfer_done"] = false },
            )
        }
        composable(Dest.RECIPE_EDIT, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            RecipeEditScreen(
                recipeId = entry.arguments?.getLong("id") ?: 0L,
                onDone = { navController.popBackStack() },
            )
        }
        composable(
            Dest.INGREDIENT_EDIT,
            arguments = listOf(
                navArgument("recipeId") { type = NavType.LongType },
                navArgument("stageId") { type = NavType.LongType },
                navArgument("index") { type = NavType.IntType },
            ),
        ) { entry ->
            IngredientEditScreen(
                recipeId = entry.arguments?.getLong("recipeId") ?: 0L,
                stageId = entry.arguments?.getLong("stageId") ?: 0L,
                index = entry.arguments?.getInt("index") ?: -1,
                onDone = { navController.popBackStack() },
            )
        }
        composable(
            Dest.STAGE_EDIT,
            arguments = listOf(
                navArgument("recipeId") { type = NavType.LongType },
                navArgument("stageId") { type = NavType.LongType },
            ),
        ) { entry ->
            StageEditScreen(
                recipeId = entry.arguments?.getLong("recipeId") ?: 0L,
                stageId = entry.arguments?.getLong("stageId") ?: 0L,
                onDone = { navController.popBackStack() },
            )
        }
        composable(
            Dest.TRANSFER,
            arguments = listOf(
                navArgument("recipeId") { type = NavType.LongType },
                navArgument("portions") { type = NavType.IntType },
            ),
        ) { entry ->
            TransferScreen(
                recipeId = entry.arguments?.getLong("recipeId") ?: 0L,
                portions = entry.arguments?.getInt("portions") ?: 1,
                onConfirmed = {
                    navController.previousBackStackEntry?.savedStateHandle?.set("transfer_done", true)
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Dest.PANTRY_EDIT, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            ItemEditScreen(
                itemId = entry.arguments?.getLong("id") ?: 0L,
                isPantry = true,
                onDone = { navController.popBackStack() },
            )
        }
        composable(Dest.PANTRY_INVENTORY) {
            PantryInventoryScreen(
                onDone = { navController.popBackStack() },
            )
        }

        // Kamera-Scanner als Panel (verlassen per System-Zurück-Geste).
        composable(Dest.SCAN_PRODUCT) {
            ScannerScreen(
                title = stringResource(R.string.nav_scan),
                prompt = stringResource(R.string.scan_barcode_prompt),
                formats = ProductBarcodeFormats,
                onResult = { code ->
                    navController.popBackStack()
                    lookupBarcode(code)
                },
            )
        }
        composable(Dest.SCAN_QR) {
            ScannerScreen(
                title = stringResource(R.string.action_scan_qr),
                prompt = stringResource(R.string.scan_qr_prompt),
                formats = QrCodeFormats,
                onResult = { content ->
                    // Ergebnis an die Rezeptliste zurückreichen (dort Import).
                    navController.previousBackStackEntry?.savedStateHandle?.set("scanned_qr", content)
                    navController.popBackStack()
                },
            )
        }
        composable(Dest.SCAN_LIST_QR) {
            ScannerScreen(
                title = stringResource(R.string.action_scan_list_qr),
                prompt = stringResource(R.string.scan_list_qr_prompt),
                formats = QrCodeFormats,
                onResult = { content ->
                    // Ergebnis an das Waren-Modul zurückreichen (dort Import).
                    navController.previousBackStackEntry?.savedStateHandle?.set("scanned_qr", content)
                    navController.popBackStack()
                },
            )
        }

        composable(Dest.PORTAL) {
            PortalSearchScreen(
                onOpenRecipe = { source, id -> navController.navigate(Dest.portalDetail(source, id)) },
            )
        }
        composable(
            Dest.PORTAL_DETAIL,
            arguments = listOf(
                navArgument("source") { type = NavType.StringType },
                navArgument("id") { type = NavType.StringType },
            ),
        ) { entry ->
            PortalDetailScreen(
                sourceId = entry.arguments?.getString("source").orEmpty(),
                recipeId = entry.arguments?.getString("id").orEmpty(),
                onBack = { navController.popBackStack() },
                onImported = { newId ->
                    // Direkt zum importierten Rezept; die Portal-Vorschau aus dem
                    // Back-Stack nehmen, damit „Zurück" zur Suche führt.
                    navController.navigate(Dest.recipeDetail(newId)) {
                        popUpTo(Dest.PORTAL_DETAIL) { inclusive = true }
                    }
                },
            )
        }
        }
    }
}

// Konstante Einträge der Bottom-Bar – außerhalb des Composables, damit die
// Liste nicht bei jeder Recomposition neu gebaut wird. Der Barcode-Scan hängt
// als reine Aktions-Zelle (kein Navigationsziel) hinter diesen Einträgen.
private val bottomBarEntries = listOf(
    Triple(Dest.GOODS, R.drawable.ic_shopping_cart, R.string.nav_goods),
    Triple(Dest.RECIPES, R.drawable.ic_menu_book, R.string.nav_recipes),
    Triple(Dest.PORTAL, R.drawable.ic_explore, R.string.nav_portal),
)

// Maße nach Material-3-Spezifikation der Navigation Bar.
private val BarHeight = 80.dp
private val IndicatorWidth = 64.dp
private val IndicatorHeight = 32.dp
private val IndicatorTopOffset = 16.dp

/**
 * Eine Zelle der Bottom-Bar: Icon über Beschriftung. [selected] steuert Tint,
 * Größe und Beschriftungsfarbe – alle drei blenden weich um, passend zur
 * gleitenden Auswahl-Pille. Das Klick-Verhalten kommt über [modifier], damit
 * Modul-Zellen (`selectable`) und die Scan-Zelle (`clickable`) dasselbe
 * Erscheinungsbild teilen.
 */
@Composable
private fun BottomBarCell(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val blue = colorResource(R.color.blue)
    val iconTint by animateColorAsState(
        targetValue = if (selected) blue else blue.copy(alpha = 0.6f),
        animationSpec = tween(durationMillis = 300),
        label = "iconTint",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 300),
        label = "labelColor",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.1f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "iconScale",
    )

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(IndicatorTopOffset))
        Box(
            modifier = Modifier.size(IndicatorWidth, IndicatorHeight),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = stringResource(label),
                tint = iconTint,
                modifier = Modifier.scale(iconScale),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
        )
    }
}

/**
 * Eigene Bottom-Bar statt [androidx.compose.material3.NavigationBar]: Dort hat
 * jeder Eintrag seinen eigenen Indikator, der nur ein-/ausblendet. Hier gibt es
 * genau eine Highlight-Pille, die per Feder-Animation zum gewählten Eintrag
 * gleitet; Icon-Farbe und -Größe blenden weich mit. Die letzte Zelle ist der
 * Barcode-Scan ([onScan]): eine Aktion, die zwar kein Modul öffnet, aber solange
 * ihr Panel oben liegt genauso hervorgehoben wird wie ein Modul – die Leiste
 * zeigt so immer, wo man gerade ist.
 */
@Composable
private fun FoodioBottomBar(
    navController: NavHostController,
    currentRoute: String?,
    onScan: () -> Unit,
) {
    // Die Scan-Zelle sitzt hinter den Modulen und trägt deren nächsten Index.
    val scanIndex = bottomBarEntries.size
    val selectedIndex = if (currentRoute == Dest.SCAN_PRODUCT) {
        scanIndex
    } else {
        bottomBarEntries.indexOfFirst { it.first == currentRoute }
    }

    Surface(
        color = NavigationBarDefaults.containerColor,
        tonalElevation = NavigationBarDefaults.Elevation,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                .height(BarHeight),
        ) {
            // +1 für die Scan-Zelle am Ende.
            val itemWidth = maxWidth / (bottomBarEntries.size + 1)

            if (selectedIndex >= 0) {
                val indicatorX by animateDpAsState(
                    targetValue = itemWidth * selectedIndex + (itemWidth - IndicatorWidth) / 2,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "indicatorX",
                )
                Box(
                    modifier = Modifier
                        .offset(x = indicatorX, y = IndicatorTopOffset)
                        .size(IndicatorWidth, IndicatorHeight)
                        .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                )
            }

            Row(modifier = Modifier.fillMaxSize().selectableGroup()) {
                bottomBarEntries.forEachIndexed { index, (route, icon, label) ->
                    BottomBarCell(
                        icon = icon,
                        label = label,
                        selected = index == selectedIndex,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = index == selectedIndex,
                                // Kein Ripple über die ganze Zelle – die gleitende
                                // Pille ist das einzige Auswahl-Feedback.
                                interactionSource = null,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (currentRoute != route) {
                                        // Ein offenes Scanner-Panel zuerst schließen: Es ist eine
                                        // Aktion, kein Tab-Inhalt. Bliebe es auf dem Back-Stack,
                                        // würde `saveState` es als Teil des verlassenen Moduls
                                        // sichern – und `restoreState` es beim nächsten Wechsel in
                                        // dieses Modul erneut öffnen.
                                        if (currentRoute in Dest.scanRoutes) navController.popBackStack()
                                        navController.navigate(route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                            ),
                    )
                }

                // Scan-Zelle: löst den Barcode-Scan aus. Kein Navigationsziel im
                // Sinne eines Moduls, aber solange ihr Panel offen ist, liegt die
                // Auswahl-Pille auf ihr.
                BottomBarCell(
                    icon = R.drawable.ic_barcode_scanner,
                    label = R.string.nav_scan,
                    selected = selectedIndex == scanIndex,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            role = Role.Button,
                            onClick = onScan,
                        ),
                )
            }
        }
    }
}
