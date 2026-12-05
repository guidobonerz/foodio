package de.drazil.foodio.ui.share

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.drazil.foodio.R
import de.drazil.foodio.data.bluetooth.BluetoothPeer
import de.drazil.foodio.ui.components.PrimaryButton
import de.drazil.foodio.ui.theme.BrandBlue
import de.drazil.foodio.ui.theme.Dimens

/**
 * Bottom-Sheet zum Senden eines Rezepts oder der Einkaufsliste per Bluetooth:
 * listet die gekoppelten Smartphones/Tablets, ein Tipp sendet. Das Zielgerät muss dafür
 * das [BluetoothReceiveSheet] geöffnet haben.
 */
@Composable
fun BluetoothSendSheet(
    content: ShareContent,
    onDismiss: () -> Unit,
    viewModel: BluetoothShareViewModel = viewModel(factory = BluetoothShareViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val title = when (content) {
        is ShareContent.Recipe -> content.title.ifBlank { stringResource(R.string.recipe_unnamed) }
        ShareContent.ShoppingList -> stringResource(R.string.bt_shopping_list)
    }
    BluetoothSheet(
        title = title,
        subtitle = stringResource(R.string.action_send_bluetooth),
        onDismiss = onDismiss,
        viewModel = viewModel,
    ) { devices ->
        when (val s = state) {
            is BluetoothShareState.Sending -> Progress(stringResource(R.string.bt_sending, s.deviceName))
            is BluetoothShareState.Sent -> Message(stringResource(R.string.bt_sent))
            is BluetoothShareState.Failed -> {
                Message(errorText(s.error))
                TextButton(onClick = viewModel::reset) { Text(stringResource(R.string.bt_action_retry)) }
            }
            else -> {
                Hint(stringResource(if (devices.isEmpty()) R.string.bt_no_devices else R.string.bt_send_hint))
                devices.forEach { peer ->
                    DeviceRow(peer = peer, onClick = { viewModel.send(content, peer) })
                }
                // Neues Gerät koppeln: geht nur in den System-Einstellungen.
                TextButton(
                    onClick = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
                    modifier = Modifier.padding(horizontal = Dimens.SmallGap),
                ) {
                    Text(stringResource(R.string.bt_action_settings))
                }
            }
        }
    }
}

/**
 * Bottom-Sheet zum Empfangen per Bluetooth: lauscht, solange es offen ist,
 * und importiert, was ein gekoppeltes Gerät sendet – Rezepte in die
 * Sammlung, Artikel auf die Einkaufsliste (Duplikate werden übersprungen).
 */
@Composable
fun BluetoothReceiveSheet(
    onDismiss: () -> Unit,
    viewModel: BluetoothShareViewModel = viewModel(factory = BluetoothShareViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Sichtbar machen, damit das andere Gerät dieses beim Koppeln findet –
    // ohne dass hier die Bluetooth-Einstellungen offen sein müssen.
    var visible by remember { mutableStateOf(false) }
    val discoverableLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        visible = result.resultCode != Activity.RESULT_CANCELED
    }
    val advertiseLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { ok ->
        if (ok) {
            discoverableLauncher.launch(
                Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                    .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, DISCOVERABLE_SECONDS),
            )
        }
    }
    BluetoothSheet(
        title = stringResource(R.string.action_receive_bluetooth),
        subtitle = null,
        onDismiss = onDismiss,
        viewModel = viewModel,
    ) {
        // Erst lauschen, wenn Berechtigung und Bluetooth bereitstehen.
        LaunchedEffect(Unit) { viewModel.receive() }
        when (val s = state) {
            is BluetoothShareState.Received -> {
                val recipes = s.recipes
                val items = s.items
                if (recipes.imported + recipes.skipped > 0) {
                    Message(stringResource(R.string.bt_received_recipes, recipes.imported, recipes.skipped))
                }
                if (items.imported + items.skipped > 0) {
                    Message(stringResource(R.string.bt_received_items, items.imported, items.skipped))
                }
                if (recipes.imported + recipes.skipped + items.imported + items.skipped == 0) {
                    Message(stringResource(R.string.bt_received_nothing))
                }
            }
            is BluetoothShareState.Failed -> {
                Message(errorText(s.error))
                TextButton(onClick = viewModel::receive) { Text(stringResource(R.string.bt_action_retry)) }
            }
            else -> {
                Progress(stringResource(R.string.bt_receiving))
                Hint(stringResource(if (visible) R.string.bt_visible_now else R.string.bt_visible_hint))
                TextButton(
                    onClick = { advertiseLauncher.launch(Manifest.permission.BLUETOOTH_ADVERTISE) },
                    modifier = Modifier.padding(horizontal = Dimens.SmallGap),
                ) {
                    Text(stringResource(R.string.bt_action_make_visible))
                }
            }
        }
    }
}

/**
 * Gemeinsamer Rahmen beider Sheets: Titel, Schließen-Button und die
 * Voraussetzungen (Bluetooth vorhanden, Berechtigung erteilt, eingeschaltet).
 * Erst wenn alles bereitsteht, wird [ready] mit den gekoppelten Geräten
 * angezeigt. Beim Schließen wird eine laufende Übertragung abgebrochen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BluetoothSheet(
    title: String,
    subtitle: String?,
    onDismiss: () -> Unit,
    viewModel: BluetoothShareViewModel,
    ready: @Composable ColumnScope.(devices: List<BluetoothPeer>) -> Unit,
) {
    var granted by remember { mutableStateOf(viewModel.hasPermission()) }
    var enabled by remember { mutableStateOf(viewModel.isEnabled) }
    var devices by remember { mutableStateOf(viewModel.pairedDevices()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { ok ->
        granted = ok
        devices = viewModel.pairedDevices()
    }
    val enableLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        enabled = viewModel.isEnabled
        devices = viewModel.pairedDevices()
    }

    // Berechtigung beim ersten Öffnen direkt anfragen.
    LaunchedEffect(Unit) {
        if (viewModel.isSupported && !granted) permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
    }
    // Nach der Rückkehr (z. B. aus den Bluetooth-Einstellungen) neu einlesen.
    LifecycleResumeEffect(Unit) {
        granted = viewModel.hasPermission()
        enabled = viewModel.isEnabled
        devices = viewModel.pairedDevices()
        onPauseOrDispose { }
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.reset() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = Dimens.SectionGap),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
                )
            }
            Spacer(Modifier.height(Dimens.SmallGap))
            when {
                !viewModel.isSupported -> Message(stringResource(R.string.bt_unsupported))
                !granted -> {
                    Message(stringResource(R.string.bt_permission_needed))
                    PrimaryButton(
                        text = stringResource(R.string.bt_action_grant),
                        onClick = { permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) },
                        modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
                    )
                }
                !enabled -> {
                    Message(stringResource(R.string.bt_disabled))
                    PrimaryButton(
                        text = stringResource(R.string.bt_action_enable),
                        onClick = { enableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) },
                        icon = painterResource(R.drawable.ic_bluetooth),
                        modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
                    )
                }
                else -> ready(devices)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.ScreenPadding),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
            }
        }
    }
}

/** Wie lange das Gerät nach „Sichtbar machen" für andere auffindbar bleibt. */
private const val DISCOVERABLE_SECONDS = 120

@Composable
private fun errorText(error: ShareError): String = stringResource(
    when (error) {
        ShareError.NOTHING_TO_SEND -> R.string.bt_error_nothing_to_send
        ShareError.UNREACHABLE -> R.string.bt_error_unreachable
        ShareError.CONNECTION -> R.string.bt_error_connection
        ShareError.INVALID_DATA -> R.string.bt_error_invalid
    },
)

@Composable
private fun Message(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SmallGap),
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SmallGap),
    )
}

@Composable
private fun Progress(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SmallGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(Modifier.width(24.dp).height(24.dp), strokeWidth = 3.dp)
        Spacer(Modifier.width(Dimens.FieldGap))
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun DeviceRow(peer: BluetoothPeer, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.ScreenPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_bluetooth), contentDescription = null, tint = BrandBlue)
        Spacer(Modifier.width(Dimens.FieldGap))
        Text(text = peer.name, style = MaterialTheme.typography.bodyLarge)
    }
}
