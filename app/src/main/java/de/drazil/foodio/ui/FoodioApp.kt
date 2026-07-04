package de.drazil.foodio.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import de.drazil.foodio.R
import de.drazil.foodio.ui.pantry.PantryEditScreen
import de.drazil.foodio.ui.pantry.PantryListScreen
import de.drazil.foodio.ui.portal.PortalDetailScreen
import de.drazil.foodio.ui.portal.PortalSearchScreen
import de.drazil.foodio.ui.recipe.IngredientEditScreen
import de.drazil.foodio.ui.recipe.RecipeDetailScreen
import de.drazil.foodio.ui.recipe.RecipeEditScreen
import de.drazil.foodio.ui.recipe.RecipeListScreen
import de.drazil.foodio.ui.recipe.StageEditScreen
import de.drazil.foodio.ui.recipe.TransferScreen
import de.drazil.foodio.ui.shopping.ItemEditScreen
import de.drazil.foodio.ui.shopping.ShoppingListScreen

/** Zentrale Navigationsziele (ersetzt die frühere nav_graph.xml). */
object Dest {
    const val SHOPPING = "shopping"
    const val RECIPES = "recipes"
    const val PANTRY = "pantry"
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

    const val PORTAL_DETAIL = "portal_detail/{source}/{id}"
    fun portalDetail(source: String, id: String) = "portal_detail/$source/$id"

    /** Top-Level-Ziele mit Bottom-Bar. */
    val topLevel = setOf(SHOPPING, RECIPES, PANTRY, PORTAL)
}

@Composable
fun FoodioApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Eine einzige, persistente Bottom-Bar auf App-Ebene: Beim Wechsel zwischen
    // Modulen wird nur der NavHost-Inhalt getauscht, die Leiste bleibt stehen
    // und der Auswahl-Indikator gleitet, statt bei jedem Screen neu aufzuflashen.
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (currentRoute in Dest.topLevel) {
                FoodioBottomBar(navController, currentRoute)
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Dest.SHOPPING,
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
        composable(Dest.SHOPPING) {
            ShoppingListScreen(
                onAddItem = { navController.navigate(Dest.itemEdit(0L)) },
                onEditItem = { id -> navController.navigate(Dest.itemEdit(id)) },
            )
        }
        composable(Dest.ITEM_EDIT, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            ItemEditScreen(
                itemId = entry.arguments?.getLong("id") ?: 0L,
                onDone = { navController.popBackStack() },
            )
        }

        composable(Dest.RECIPES) {
            RecipeListScreen(
                onAddRecipe = { navController.navigate(Dest.recipeEdit(0L)) },
                onOpenRecipe = { id -> navController.navigate(Dest.recipeDetail(id)) },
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

        composable(Dest.PANTRY) {
            PantryListScreen(
                onAdd = { navController.navigate(Dest.pantryEdit(0L)) },
                onEdit = { id -> navController.navigate(Dest.pantryEdit(id)) },
            )
        }
        composable(Dest.PANTRY_EDIT, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            PantryEditScreen(
                itemId = entry.arguments?.getLong("id") ?: 0L,
                onDone = { navController.popBackStack() },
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
// Liste nicht bei jeder Recomposition neu gebaut wird.
private val bottomBarEntries = listOf(
    Triple(Dest.SHOPPING, R.drawable.ic_shopping_cart, R.string.nav_shopping),
    Triple(Dest.RECIPES, R.drawable.ic_menu_book, R.string.nav_recipes),
    Triple(Dest.PANTRY, R.drawable.ic_kitchen, R.string.nav_pantry),
    Triple(Dest.PORTAL, R.drawable.ic_explore, R.string.nav_portal),
)

// Maße nach Material-3-Spezifikation der Navigation Bar.
private val BarHeight = 80.dp
private val IndicatorWidth = 64.dp
private val IndicatorHeight = 32.dp
private val IndicatorTopOffset = 16.dp

/**
 * Eigene Bottom-Bar statt [androidx.compose.material3.NavigationBar]: Dort hat
 * jeder Eintrag seinen eigenen Indikator, der nur ein-/ausblendet. Hier gibt es
 * genau eine Highlight-Pille, die per Feder-Animation zum gewählten Eintrag
 * gleitet; Icon-Farbe und -Größe blenden weich mit.
 */
@Composable
private fun FoodioBottomBar(navController: NavHostController, currentRoute: String?) {
    val selectedIndex = bottomBarEntries.indexOfFirst { it.first == currentRoute }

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
            val itemWidth = maxWidth / bottomBarEntries.size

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
                    val selected = index == selectedIndex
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

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = selected,
                                // Kein Ripple über die ganze Zelle – die gleitende
                                // Pille ist das einzige Auswahl-Feedback.
                                interactionSource = null,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (currentRoute != route) {
                                        navController.navigate(route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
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
            }
        }
    }
}
