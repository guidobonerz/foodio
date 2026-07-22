package de.drazil.foodio.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.SystemClock
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import de.drazil.foodio.R
import de.drazil.foodio.ui.theme.BrandRed
import de.drazil.foodio.ui.theme.Dimens
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Zustand des Kochtimers. Wird auf Screen-Ebene gehalten, damit der Countdown
 * auch bei geschlossenem Sheet weiterläuft und der Alarm trotzdem ertönt;
 * beim Verlassen des Screens endet er mit dem CoroutineScope.
 */
@Stable
class CookingTimerState internal constructor(
    private val scope: CoroutineScope,
    private val context: Context,
) {
    var remainingSeconds by mutableIntStateOf(0)
        private set
    var isRunning by mutableStateOf(false)
        private set

    /** Alarm ertönt gerade (Zeit abgelaufen, noch nicht quittiert). */
    var isRinging by mutableStateOf(false)
        private set

    private var job: Job? = null
    private var ringtone: Ringtone? = null

    fun start(totalSeconds: Int) {
        if (totalSeconds <= 0 || isRunning) return
        stopSound()
        isRunning = true
        // Endzeitpunkt statt Sekunden-Zählschleife, damit der Countdown auch
        // bei verzögerten Dispatches nicht driftet.
        val endAt = SystemClock.elapsedRealtime() + totalSeconds * 1000L
        job = scope.launch {
            while (true) {
                val remainingMs = endAt - SystemClock.elapsedRealtime()
                remainingSeconds = ((remainingMs + 999) / 1000).toInt().coerceAtLeast(0)
                if (remainingMs <= 0) break
                delay(200)
            }
            isRunning = false
            playSound()
        }
    }

    /** Stoppt Countdown und/oder Alarm – jederzeit möglich. */
    fun stop() {
        job?.cancel()
        job = null
        isRunning = false
        remainingSeconds = 0
        stopSound()
    }

    private fun playSound() {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return
        ringtone = RingtoneManager.getRingtone(context, uri)?.also {
            // Über den Alarm-Kanal abspielen: wie ein Wecker auch bei
            // „Nicht stören" und stummem Klingelton hörbar.
            it.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            // Signalton wiederholen, bis der Nutzer stoppt – passend zum
            // rot blinkenden Timer im Sheet.
            it.isLooping = true
            it.play()
        }
        if (ringtone != null) isRinging = true
    }

    internal fun stopSound() {
        runCatching { ringtone?.stop() }
        ringtone = null
        isRinging = false
    }
}

/** Kochtimer-Zustand, der Recompositions überlebt; Alarm endet mit dem Screen. */
@Composable
fun rememberCookingTimerState(): CookingTimerState {
    val scope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext
    val state = remember { CookingTimerState(scope, appContext) }
    DisposableEffect(state) {
        onDispose { state.stopSound() }
    }
    return state
}

/**
 * Bottom-Sheet zum Stellen des Kochtimers: Stunden/Minuten/Sekunden eingeben,
 * darunter Start bzw. Stopp. Läuft der Timer, steht statt der Eingabefelder
 * die Restzeit im Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookingTimerSheet(state: CookingTimerState, onDismiss: () -> Unit) {
    var hours by rememberSaveable { mutableIntStateOf(0) }
    var minutes by rememberSaveable { mutableIntStateOf(0) }
    var seconds by rememberSaveable { mutableIntStateOf(0) }
    val totalSeconds = hours * 3600 + minutes * 60 + seconds
    val active = state.isRunning || state.isRinging

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = Dimens.ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.timer_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(bottom = Dimens.FieldGap),
            )
            if (active) {
                // Nach Ablauf blinkt die Anzeige rot, bis der Alarm quittiert ist.
                val timerColor = if (state.isRinging) {
                    timerFlashColor(MaterialTheme.colorScheme.onSurface)
                } else {
                    Color.Unspecified
                }
                Text(
                    text = formatTimer(state.remainingSeconds),
                    style = MaterialTheme.typography.displayMedium,
                    color = timerColor,
                )
                if (state.isRinging) {
                    Text(
                        text = stringResource(R.string.timer_finished),
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandRed,
                        modifier = Modifier.padding(top = Dimens.SmallGap),
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SmallGap)) {
                    NumberWheel(
                        values = 0..23,
                        initial = hours,
                        onValueChange = { hours = it },
                        label = stringResource(R.string.timer_hours),
                        modifier = Modifier.weight(1f),
                    )
                    NumberWheel(
                        values = 0..59,
                        initial = minutes,
                        onValueChange = { minutes = it },
                        label = stringResource(R.string.timer_minutes),
                        modifier = Modifier.weight(1f),
                    )
                    NumberWheel(
                        values = 0..59,
                        initial = seconds,
                        onValueChange = { seconds = it },
                        label = stringResource(R.string.timer_seconds),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            FilledIconButton(
                onClick = { if (active) state.stop() else state.start(totalSeconds) },
                enabled = active || totalSeconds > 0,
                modifier = Modifier
                    .padding(top = Dimens.FieldGap)
                    .size(64.dp),
            ) {
                Icon(
                    painter = painterResource(if (active) R.drawable.ic_stop else R.drawable.ic_play_arrow),
                    contentDescription = stringResource(if (active) R.string.timer_stop else R.string.timer_start),
                )
            }
        }
    }
}

/**
 * Pulsierendes Rot für Alarm-Anzeigen (Timer-Ziffern, Toolbar-Icon), ausgehend
 * von [base]. Blinkt, solange die Composable im Baum ist.
 */
@Composable
fun timerFlashColor(base: Color): Color {
    val flash by rememberInfiniteTransition(label = "timerFlash").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(400), RepeatMode.Reverse),
        label = "timerFlashFraction",
    )
    return lerp(base, BrandRed, flash)
}

/**
 * Scrollbares Zahlenrad (drei sichtbare Zeilen, rastet ein): Der Wert in der
 * markierten Mittelzeile gilt. Antippen eines Werts scrollt dorthin.
 */
@Composable
private fun NumberWheel(
    values: IntRange,
    initial: Int,
    onValueChange: (Int) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val items = remember(values) { values.toList() }
    // Endlos-Rad: virtuell riesige Liste, Wert = Index modulo Anzahl.
    // Start in der Mitte, an einer Position, die dem Anfangswert entspricht.
    val startIndex = remember(items) {
        val mid = Int.MAX_VALUE / 2
        mid - mid % items.size + (initial - values.first)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    val scope = rememberCoroutineScope()
    val itemHeightPx = with(LocalDensity.current) { WheelItemHeight.toPx() }
    // Index der Zeile, die der Mitte am nächsten ist (auch während des Scrollens).
    val centerIndex by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex +
                (listState.firstVisibleItemScrollOffset / itemHeightPx).roundToInt()
        }
    }
    LaunchedEffect(listState, items) {
        snapshotFlow { listState.isScrollInProgress to centerIndex }
            .collect { (scrolling, index) -> if (!scrolling) onValueChange(items[index % items.size]) }
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = Dimens.TinyGap),
        )
        Box {
            LazyColumn(
                state = listState,
                flingBehavior = rememberSnapFlingBehavior(listState),
                contentPadding = PaddingValues(vertical = WheelItemHeight),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WheelItemHeight * 3),
            ) {
                items(count = Int.MAX_VALUE) { index ->
                    val value = items[index % items.size]
                    val selected = index == centerIndex
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(WheelItemHeight)
                            .clickable { scope.launch { listState.animateScrollToItem(index) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = String.format(Locale.ROOT, "%02d", value),
                            style = if (selected) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
            // Markierung der Mittelzeile
            Column(Modifier.matchParentSize()) {
                Spacer(Modifier.height(WheelItemHeight))
                HorizontalDivider()
                Spacer(Modifier.height(WheelItemHeight))
                HorizontalDivider()
            }
        }
    }
}

private val WheelItemHeight = 40.dp

/** Formatiert Sekunden als H:MM:SS bzw. MM:SS. */
private fun formatTimer(totalSeconds: Int): String {
    val h = totalSeconds / 3600
    val m = totalSeconds % 3600 / 60
    val s = totalSeconds % 60
    return if (h > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.ROOT, "%02d:%02d", m, s)
    }
}
