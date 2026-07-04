package de.drazil.foodio.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import de.drazil.foodio.R
import de.drazil.foodio.ui.theme.BrandRed
import de.drazil.foodio.ui.theme.White

/**
 * Standard-Löschfrage („%1$s wirklich löschen?") mit dem eingesetzten [name]
 * **weiß und fett** hervorgehoben, damit sofort erkennbar ist, was gelöscht
 * würde. Baut den Text aus der rohen Ressource (Platzhalter unformatiert),
 * damit die Hervorhebung exakt den Namen trifft.
 */
@Composable
fun deleteConfirmMessage(name: String): AnnotatedString {
    val template = stringResource(R.string.confirm_delete_named)
    return buildAnnotatedString {
        val placeholder = "%1\$s"
        val idx = template.indexOf(placeholder)
        if (idx < 0) {
            append(template)
            return@buildAnnotatedString
        }
        append(template.substring(0, idx))
        withStyle(SpanStyle(color = White, fontWeight = FontWeight.Bold)) { append(name) }
        append(template.substring(idx + placeholder.length))
    }
}

/**
 * Generischer Bestätigungsdialog vor dem Löschen. Wird angezeigt, solange
 * [pending] != null ist; [message] beschreibt das zu löschende Objekt –
 * für die Standardfrage mit hervorgehobenem Namen [deleteConfirmMessage]
 * verwenden. Der Aufrufer hält den [pending]-Zustand und setzt ihn in
 * [onConfirm]/[onDismiss] zurück.
 */
@Composable
fun <T> DeleteConfirmDialog(
    pending: T?,
    message: @Composable (T) -> AnnotatedString,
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
