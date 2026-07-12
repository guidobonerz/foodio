package de.drazil.foodio.ui.settings

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.drazil.foodio.R
import de.drazil.foodio.data.remote.UpdateCheckState
import de.drazil.foodio.ui.theme.Dimens

/**
 * „Über Foodio": Logo mit der Versionsnummer darunter. Die Version kommt aus
 * dem PackageManager (versionName) – bei Tag-Builds in GitHub Actions folgt
 * sie dem Git-Tag (siehe app/build.gradle.kts). Beim Öffnen wird sie gegen
 * das jüngste GitHub-Release geprüft; gibt es eine neuere Version, führt der
 * Download-Knopf zum APK bzw. zur Release-Seite. Geöffnet wird der Dialog
 * über den eigenen Eintrag im Überlaufmenü (siehe SettingsMenuAction).
 */
@Composable
fun AboutDialog(
    onDismiss: () -> Unit,
    updateViewModel: AppUpdateViewModel = viewModel(factory = AppUpdateViewModel.Factory),
) {
    val context = LocalContext.current
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "–" }
    }

    LaunchedEffect(Unit) { updateViewModel.check() }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.SmallGap),
            ) {
                Image(
                    painter = painterResource(R.drawable.foodio_splash_logo),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.size(160.dp),
                )
                Text(
                    text = stringResource(R.string.about_version, versionName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                when (updateState) {
                    UpdateCheckState.Idle -> Unit
                    UpdateCheckState.Checking -> UpdateStatusText(stringResource(R.string.about_update_checking))
                    UpdateCheckState.UpToDate -> UpdateStatusText(stringResource(R.string.about_up_to_date))
                    UpdateCheckState.Failed -> UpdateStatusText(stringResource(R.string.about_update_error))
                    is UpdateCheckState.UpdateAvailable -> {
                        val available = updateState as UpdateCheckState.UpdateAvailable
                        UpdateStatusText(stringResource(R.string.about_update_available, available.version))
                        Button(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, available.url.toUri()))
                        }) {
                            Text(stringResource(R.string.about_update_download))
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun UpdateStatusText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
