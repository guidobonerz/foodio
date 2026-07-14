package de.drazil.foodio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import de.drazil.foodio.R
import de.drazil.foodio.ui.theme.BrandRed
import de.drazil.foodio.ui.theme.Dimens
import de.drazil.foodio.ui.theme.White

/**
 * Bestätigungs-Panel als Modal-Bottom-Sheet (ersetzt die früheren
 * [androidx.compose.material3.AlertDialog]s): Titel, Beschreibungstext und
 * darunter rechtsbündig Abbrechen-/Bestätigen-Aktion. Wischen oder Tippen
 * neben das Sheet bricht ebenfalls ab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmSheet(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    confirmColor: Color = Color.Unspecified,
    dismissLabel: String = stringResource(R.string.action_cancel),
    text: @Composable () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = Dimens.SectionGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.SmallGap),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            // Beschreibungstext im Dialog-Look (gedämpfte Farbe, bodyMedium).
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(dismissLabel) }
                TextButton(onClick = onConfirm) { Text(confirmLabel, color = confirmColor) }
            }
        }
    }
}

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
 * Generische Bestätigung vor dem Löschen als Bottom-Sheet. Wird angezeigt,
 * solange [pending] != null ist; [message] beschreibt das zu löschende Objekt –
 * für die Standardfrage mit hervorgehobenem Namen [deleteConfirmMessage]
 * verwenden. Der Aufrufer hält den [pending]-Zustand und setzt ihn in
 * [onConfirm]/[onDismiss] zurück.
 */
@Composable
fun <T> DeleteConfirmSheet(
    pending: T?,
    message: @Composable (T) -> AnnotatedString,
    onConfirm: (T) -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.confirm_delete_title),
) {
    val item = pending ?: return
    ConfirmSheet(
        title = title,
        onDismiss = onDismiss,
        confirmLabel = stringResource(R.string.action_delete),
        confirmColor = BrandRed,
        onConfirm = { onConfirm(item) },
    ) {
        Text(message(item))
    }
}
