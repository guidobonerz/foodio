package de.drazil.foodio.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import de.drazil.foodio.R
import de.drazil.foodio.ui.settings.SettingsSheet

/**
 * Drei-Punkte-Überlaufmenü oben rechts in der Top-Bar der Hauptscreens –
 * der einzige Weg in das Einstellungs-Modul. Der Eintrag „Einstellungen"
 * öffnet das [SettingsSheet] als Popup über dem aktuellen Screen (kein
 * Navigationsziel). Als **letzte** Aktion in `FoodioScaffold(actions = …)`
 * einhängen, damit es ganz rechts sitzt.
 */
@Composable
fun SettingsMenuAction() {
    var expanded by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    // Box als Anker: das Menü klappt direkt unter dem Icon auf.
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.action_more),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.nav_settings)) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_settings), contentDescription = null)
                },
                onClick = {
                    expanded = false
                    showSettings = true
                },
            )
        }
    }

    if (showSettings) {
        SettingsSheet(onDismiss = { showSettings = false })
    }
}
