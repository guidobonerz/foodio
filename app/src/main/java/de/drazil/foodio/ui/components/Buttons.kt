package de.drazil.foodio.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import de.drazil.foodio.ui.theme.BrandBlue
import de.drazil.foodio.ui.theme.BrandOrange
import de.drazil.foodio.ui.theme.Dimens

/** Primärer Aktions-Button (vormals Save-MaterialButton): blau mit orangem Inhalt. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: Painter? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = BrandBlue,
            contentColor = BrandOrange,
        ),
    ) {
        if (icon != null) {
            Icon(painter = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(Dimens.SmallGap))
        }
        Text(text)
    }
}

/** Floating Action Button im Marken-Look: blauer Kreis, oranges Icon. */
@Composable
fun FoodioFab(
    onClick: () -> Unit,
    icon: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = BrandBlue,
        contentColor = BrandOrange,
    ) {
        Icon(painter = icon, contentDescription = contentDescription)
    }
}

/** Kleiner Icon-Button für Listenzeilen (Bearbeiten/Löschen). */
@Composable
fun RowIconButton(
    icon: Painter,
    contentDescription: String?,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier.size(Dimens.IconButtonSize)) {
        Icon(painter = icon, contentDescription = contentDescription, tint = tint)
    }
}
