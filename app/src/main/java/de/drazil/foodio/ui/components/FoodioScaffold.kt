package de.drazil.foodio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import de.drazil.foodio.R
import kotlinx.coroutines.delay

/**
 * Einheitliches Gerüst für alle Screens: Material3-[Scaffold] mit Top-Bar
 * (optional mit Zurück-Pfeil), Aktionen, FAB, Bottom-Bar und Snackbar.
 * Entspricht dem früheren MaterialToolbar-Muster der Fragmente.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodioScaffold(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    floatingActionButton: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { ScrollingTitle(title) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_left),
                                contentDescription = stringResource(R.string.action_back)
                            )
                        }
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors()
            )
        },
        bottomBar = bottomBar,
        floatingActionButton = floatingActionButton,
        snackbarHost = {
            if (snackbarHostState != null) SnackbarHost(snackbarHostState)
        },
        content = content
    )
}

/**
 * Einzeiliger Titel; ist er breiter als der verfügbare Platz, scrollt er
 * langsam ans Textende und wieder zurück (Ping-Pong), sonst statisch.
 */
@Composable
private fun ScrollingTitle(text: String, modifier: Modifier = Modifier) {
    var containerWidth by remember { mutableIntStateOf(0) }
    var textWidth by remember { mutableIntStateOf(0) }
    val offset = remember { Animatable(0f) }
    val overflow = (textWidth - containerWidth).coerceAtLeast(0)
    val density = LocalDensity.current
    LaunchedEffect(text, overflow) {
        offset.snapTo(0f)
        if (overflow == 0) return@LaunchedEffect
        val durationMs = with(density) {
            (overflow.toDp().value / TITLE_SCROLL_DP_PER_SECOND * 1000f)
                .toInt().coerceAtLeast(600)
        }
        while (true) {
            delay(TITLE_SCROLL_EDGE_PAUSE_MS)
            offset.animateTo(-overflow.toFloat(), tween(durationMs, easing = LinearEasing))
            delay(TITLE_SCROLL_EDGE_PAUSE_MS)
            offset.animateTo(0f, tween(durationMs, easing = LinearEasing))
        }
    }
    Box(
        modifier
            .fillMaxWidth()
            .clipToBounds()
            .onSizeChanged { containerWidth = it.width }
    ) {
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                .graphicsLayer { translationX = offset.value }
                .onSizeChanged { textWidth = it.width }
        )
    }
}

private const val TITLE_SCROLL_DP_PER_SECOND = 40f
private const val TITLE_SCROLL_EDGE_PAUSE_MS = 1200L

/** Bequemer Snackbar-State, der über Recompositions stabil bleibt. */
@Composable
fun rememberSnackbarHostState(): SnackbarHostState = remember { SnackbarHostState() }
