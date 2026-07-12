package de.drazil.foodio.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.drazil.foodio.R
import de.drazil.foodio.data.prefs.DisplayKeepAwake
import de.drazil.foodio.data.prefs.PantryZeroAction
import de.drazil.foodio.ui.theme.BrandBlue
import de.drazil.foodio.ui.theme.Dimens

/**
 * Einstellungs-Modul als Bottom-Sheet-Popup – gleicher Aufbau wie das
 * Filter-Panel des Kochportals (Titelzeile, Abschnitts-Überschrift,
 * umbrechende FilterChips). Abschnitte: Display-Zeit (wie lange das Display
 * anbleibt, während die App aktiv ist) und die Reaktion auf leer gewordene
 * Vorrat-Einträge; weitere Einstellungen bekommen hier ihren eigenen
 * Abschnitt. Änderungen wirken sofort – „Schließen" (oder Wischen/Tippen
 * daneben) schließt nur das Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    onDismiss: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val keepAwake by viewModel.displayKeepAwake.collectAsStateWithLifecycle()
    val pantryZero by viewModel.pantryZeroAction.collectAsStateWithLifecycle()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = Dimens.SectionGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.SmallGap),
        ) {
            Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.titleLarge)

            SectionTitle(stringResource(R.string.settings_keep_awake_title))
            ChipFlow {
                keepAwakeOptions().forEach { (value, label) ->
                    FilterChip(
                        selected = value == keepAwake,
                        onClick = { viewModel.setDisplayKeepAwake(value) },
                        label = { Text(label) },
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_keep_awake_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SectionTitle(stringResource(R.string.settings_pantry_zero_title))
            ChipFlow {
                pantryZeroOptions().forEach { (value, label) ->
                    FilterChip(
                        selected = value == pantryZero,
                        onClick = { viewModel.setPantryZeroAction(value) },
                        label = { Text(label) },
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_pantry_zero_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_close))
            }
        }
    }
}

@Composable
private fun keepAwakeOptions(): List<Pair<DisplayKeepAwake, String>> = listOf(
    DisplayKeepAwake.SYSTEM to stringResource(R.string.keep_awake_system),
    DisplayKeepAwake.MIN_1 to stringResource(R.string.keep_awake_min_1),
    DisplayKeepAwake.MIN_2 to stringResource(R.string.keep_awake_min_2),
    DisplayKeepAwake.MIN_5 to stringResource(R.string.keep_awake_min_5),
    DisplayKeepAwake.MIN_10 to stringResource(R.string.keep_awake_min_10),
    DisplayKeepAwake.ALWAYS to stringResource(R.string.keep_awake_always),
)

@Composable
private fun pantryZeroOptions(): List<Pair<PantryZeroAction, String>> = listOf(
    PantryZeroAction.NONE to stringResource(R.string.pantry_zero_none),
    PantryZeroAction.ASK to stringResource(R.string.pantry_zero_ask),
    PantryZeroAction.AUTO_ADD to stringResource(R.string.pantry_zero_auto),
)

// Bewusst dieselben kleinen Bausteine wie im Filter-Panel des Kochportals
// (dort private) – nur die Abschnitts-Überschriften sind hier in Markenblau
// statt onSurfaceVariant gehalten.

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = BrandBlue,
    )
}

/** Umbrechende Chip-Reihe. */
@Composable
private fun ChipFlow(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SmallGap),
        verticalArrangement = Arrangement.spacedBy(Dimens.TinyGap),
    ) { content() }
}
