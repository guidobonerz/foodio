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
import de.drazil.foodio.ui.settings.AboutSheet
import de.drazil.foodio.ui.settings.LanguageSheet
import de.drazil.foodio.ui.settings.SettingsSheet
import de.drazil.foodio.ui.share.BluetoothReceiveSheet

/**
 * Drei-Punkte-Überlaufmenü oben rechts in der Top-Bar der Hauptscreens –
 * der einzige Weg in das Einstellungs-Modul. Der Eintrag „Einstellungen"
 * öffnet das [SettingsSheet] als Popup über dem aktuellen Screen (kein
 * Navigationsziel); darunter wählt „Sprache" die App-Sprache im
 * [LanguageSheet], und „Über Foodio" öffnet das [AboutSheet] (Logo,
 * Version, Update-Prüfung) – beide ebenfalls als Bottom-Sheet. Ganz unten
 * öffnet „Per Bluetooth empfangen" das [BluetoothReceiveSheet] (app-weiter
 * Empfang geteilter Rezepte/Einkaufslisten). Als **letzte** Aktion in
 * `FoodioScaffold(actions = …)` einhängen, damit es ganz rechts sitzt.
 */
@Composable
fun SettingsMenuAction() {
    var expanded by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showLanguage by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showBluetoothReceive by remember { mutableStateOf(false) }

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
            DropdownMenuItem(
                text = { Text(stringResource(R.string.settings_language)) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_language), contentDescription = null)
                },
                onClick = {
                    expanded = false
                    showLanguage = true
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.settings_about)) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_info), contentDescription = null)
                },
                onClick = {
                    expanded = false
                    showAbout = true
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_receive_bluetooth)) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_bluetooth), contentDescription = null)
                },
                onClick = {
                    expanded = false
                    showBluetoothReceive = true
                },
            )
        }
    }

    if (showBluetoothReceive) {
        BluetoothReceiveSheet(onDismiss = { showBluetoothReceive = false })
    }

    if (showSettings) {
        SettingsSheet(onDismiss = { showSettings = false })
    }

    if (showLanguage) {
        LanguageSheet(onDismiss = { showLanguage = false })
    }

    if (showAbout) {
        AboutSheet(onDismiss = { showAbout = false })
    }
}
