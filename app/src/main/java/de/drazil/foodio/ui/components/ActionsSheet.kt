package de.drazil.foodio.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.drazil.foodio.ui.theme.Dimens

/**
 * Modal-Bottom-Sheet für die Aktionen eines Listeneintrags (Drei-Punkte-Menü):
 * Titelzeile + [SheetAction]-Zeilen als Inhalt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionsSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(bottom = Dimens.ScreenPadding)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SmallGap),
            )
            content()
        }
    }
}

/** Eine antippbare Aktionszeile im Sheet: getöntes Icon + Beschriftung. */
@Composable
fun SheetAction(icon: Painter, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.ScreenPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = icon, contentDescription = null, tint = tint)
        Spacer(Modifier.width(Dimens.FieldGap))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
