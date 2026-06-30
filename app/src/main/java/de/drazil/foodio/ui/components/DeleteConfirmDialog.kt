package de.drazil.foodio.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.drazil.foodio.R
import de.drazil.foodio.ui.theme.BrandRed

/**
 * Generischer Bestätigungsdialog vor dem Löschen. Wird angezeigt, solange
 * [pending] != null ist; [message] beschreibt das zu löschende Objekt. Der
 * Aufrufer hält den [pending]-Zustand und setzt ihn in [onConfirm]/[onDismiss]
 * zurück.
 */
@Composable
fun <T> DeleteConfirmDialog(
    pending: T?,
    message: @Composable (T) -> String,
    onConfirm: (T) -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.confirm_delete_title),
) {
    val item = pending ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message(item)) },
        confirmButton = {
            TextButton(onClick = { onConfirm(item) }) {
                Text(stringResource(R.string.action_delete), color = BrandRed)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
