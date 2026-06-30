package de.drazil.foodio.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.mohamedrejeb.richeditor.model.RichTextState
import de.drazil.foodio.R
import de.drazil.foodio.ui.theme.BrandBlue

/**
 * Lädt gespeicherte Zubereitungstexte in einen [RichTextState]. Neuere Rezepte
 * werden als HTML gespeichert; importierte/alte als Klartext (mit Zeilenumbrüchen).
 * Heuristik: enthält der Text Tags, als HTML interpretieren, sonst als Klartext.
 */
fun RichTextState.loadSteps(steps: String) {
    if (steps.contains('<') && steps.contains('>')) setHtml(steps) else setText(steps)
}

/**
 * Formatierungsleiste (fett, kursiv, unterstrichen, Listen) für den
 * Rich-Text-Editor (Compose Rich Editor / Quill-ähnlich).
 */
@Composable
fun RichTextToolbar(state: RichTextState, modifier: Modifier = Modifier) {
    val span = state.currentSpanStyle
    Row(modifier = modifier.horizontalScroll(rememberScrollState())) {
        ToggleButton(
            icon = painterResource(R.drawable.ic_format_bold),
            description = stringResource(R.string.action_bold),
            active = span.fontWeight == FontWeight.Bold,
            onClick = { state.toggleSpanStyle(SpanStyle(fontWeight = FontWeight.Bold)) },
        )
        ToggleButton(
            icon = painterResource(R.drawable.ic_format_italic),
            description = stringResource(R.string.action_italic),
            active = span.fontStyle == FontStyle.Italic,
            onClick = { state.toggleSpanStyle(SpanStyle(fontStyle = FontStyle.Italic)) },
        )
        ToggleButton(
            icon = painterResource(R.drawable.ic_format_underlined),
            description = stringResource(R.string.action_underline),
            active = span.textDecoration == TextDecoration.Underline,
            onClick = { state.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.Underline)) },
        )
        ToggleButton(
            icon = painterResource(R.drawable.ic_format_list_bulleted),
            description = stringResource(R.string.action_list_bulleted),
            active = state.isUnorderedList,
            onClick = { state.toggleUnorderedList() },
        )
        ToggleButton(
            icon = painterResource(R.drawable.ic_format_list_numbered),
            description = stringResource(R.string.action_list_numbered),
            active = state.isOrderedList,
            onClick = { state.toggleOrderedList() },
        )
    }
}

@Composable
private fun ToggleButton(icon: Painter, description: String, active: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = icon,
            contentDescription = description,
            tint = if (active) BrandBlue else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
