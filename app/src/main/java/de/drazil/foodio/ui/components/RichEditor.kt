package de.drazil.foodio.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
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

/**
 * Knopf mit Auswahlmenü, das einen Mengen-Platzhalter (`{{Zutat}}`) an der
 * Cursor-Position in den Zubereitungstext einfügt: Der Nutzer wählt eine der
 * [ingredientNames], deren skalierte Menge später im Anzeigetext erscheint.
 * Ohne Zutaten ist der Knopf deaktiviert (z. B. bei noch nicht gespeicherten
 * Rezepten ohne Zutaten).
 */
@Composable
fun InsertAmountButton(
    ingredientNames: List<String>,
    onInsert: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(
            onClick = { expanded = true },
            enabled = ingredientNames.isNotEmpty(),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_tag),
                contentDescription = stringResource(R.string.action_insert_amount),
                tint = if (ingredientNames.isEmpty()) {
                    androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                } else {
                    BrandBlue
                },
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            ingredientNames.forEach { name ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onInsert(name)
                        expanded = false
                    },
                )
            }
        }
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
