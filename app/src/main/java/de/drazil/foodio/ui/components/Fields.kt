package de.drazil.foodio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.drazil.foodio.R
import de.drazil.foodio.ui.common.formatQuantity
import de.drazil.foodio.ui.theme.BrandOrange
import de.drazil.foodio.ui.theme.FieldDark
import de.drazil.foodio.ui.theme.FieldStroke
import de.drazil.foodio.ui.theme.White

/**
 * Eingabe-Komponenten im Marken-Look (vormals Styles `SettingsFieldLayout`,
 * `AutocompleteFieldLayout`, `DropdownMenuLayout`): dunkles Feld (#404040),
 * weißer fetter Text, orange Beschriftung, cyan-blauer Rahmen.
 */
@Composable
fun foodioFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = FieldDark,
    unfocusedContainerColor = FieldDark,
    disabledContainerColor = FieldDark,
    errorContainerColor = FieldDark,
    focusedTextColor = White,
    unfocusedTextColor = White,
    focusedBorderColor = FieldStroke,
    unfocusedBorderColor = FieldStroke,
    cursorColor = White,
    focusedLabelColor = BrandOrange,
    unfocusedLabelColor = BrandOrange,
)

private val FieldTextStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = White)

/** Kreuz am rechten Feldrand, das die Eingabe leert. */
@Composable
private fun ClearFieldButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_clear_input))
    }
}

/**
 * Schwebende Feld-Beschriftung. Erst wenn das Label nach oben schwebt
 * ([floated], d. h. Fokus oder Inhalt), bekommt es die kleine „Plakette":
 * dunkler Hintergrund mit blauem, abgerundetem Rahmen. Material platziert das
 * geschwebte Label mittig auf der Rahmenlinie, die Plakette sitzt dadurch
 * direkt auf dem Feldrahmen. Im Ruhezustand (im Feld) bleibt es reiner Text.
 */
@Composable
private fun FieldLabel(text: String, floated: Boolean) {
    if (!floated) {
        Text(text)
        return
    }
    val shape = RoundedCornerShape(6.dp)
    Text(
        text = text,
        modifier = Modifier
            // Material spart die Rahmenlinie 4 dp breiter je Seite aus als das
            // gemeldete Label. Deshalb 4 dp je Seite schmaler melden, aber in
            // voller Größe zeichnen – so schließt der Plaketten-Rahmen links
            // und rechts bündig an die Rahmenlinie des Feldes an.
            .layout { measurable, constraints ->
                val cutoutPadding = 4.dp.roundToPx()
                val placeable = measurable.measure(constraints)
                val width = (placeable.width - 2 * cutoutPadding).coerceAtLeast(0)
                layout(width, placeable.height) {
                    placeable.place(-cutoutPadding, 0)
                }
            }
            .background(FieldDark, shape)
            .border(1.dp, FieldStroke, shape)
            .padding(horizontal = 6.dp),
    )
}

/**
 * Einzeiliges/mehrzeiliges Textfeld. Enthält es Text, erscheint rechts ein
 * Kreuz zum Leeren; ein eigenes [trailingIcon] hat Vorrang. Über [imeAction]
 * und [onImeAction] lässt sich die Bestätigen-Taste der Tastatur belegen
 * (z. B. „Suchen").
 */
@Composable
fun FoodioTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isError: Boolean = false,
    supportingText: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { FieldLabel(label, floated = focused || value.isNotEmpty()) },
        singleLine = singleLine,
        minLines = minLines,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        trailingIcon = trailingIcon ?: if (value.isNotEmpty()) {
            { ClearFieldButton(onClick = { onValueChange("") }) }
        } else {
            null
        },
        textStyle = FieldTextStyle,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = if (onImeAction != null) KeyboardActions { onImeAction() } else KeyboardActions.Default,
        colors = foodioFieldColors(),
        interactionSource = interactionSource,
    )
}

/**
 * Zahlenfeld als Spinner: Minus-/Plus-Knöpfe im Feld schalten in [step]-Schritten,
 * direkte Eingabe (Dezimaltastatur) bleibt möglich. Werte unter [minValue] sind
 * über die Knöpfe nicht erreichbar; ein leeres Feld springt mit Plus auf [minValue].
 */
@Composable
fun FoodioNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Decimal,
    step: Double = 1.0,
    minValue: Double = 0.0,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val current = value.replace(',', '.').toDoubleOrNull()
    val spinnerIconColors = IconButtonDefaults.iconButtonColors(contentColor = BrandOrange)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { FieldLabel(label, floated = focused || value.isNotEmpty()) },
        singleLine = true,
        isError = isError,
        leadingIcon = {
            IconButton(
                onClick = { onValueChange(formatQuantity(((current ?: minValue) - step).coerceAtLeast(minValue))) },
                enabled = current == null || current > minValue,
                colors = spinnerIconColors,
            ) {
                Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.action_decrease))
            }
        },
        trailingIcon = {
            IconButton(
                onClick = { onValueChange(formatQuantity(((current ?: 0.0) + step).coerceAtLeast(minValue))) },
                colors = spinnerIconColors,
            ) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.action_increase))
            }
        },
        textStyle = FieldTextStyle.copy(textAlign = TextAlign.Center),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboardType),
        colors = foodioFieldColors(),
        interactionSource = interactionSource,
    )
}

/** Auswahl-Dropdown (vormals Exposed-Dropdown für Einheit/Shop). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> FoodioDropdownField(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = optionLabel(selected),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            // Dropdowns zeigen immer einen Wert – das Label schwebt daher immer.
            label = { FieldLabel(label, floated = true) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            textStyle = FieldTextStyle,
            colors = foodioFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

/**
 * Editierbares Feld mit Namensvorschlägen (vormals MaterialAutoCompleteTextView
 * + setNameSuggestions). Tippt der Nutzer, werden passende Vorschläge angezeigt;
 * der eingegebene Text bleibt frei wählbar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutocompleteField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    suggestions: List<String>,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val matches = remember(value, suggestions) {
        if (value.isBlank()) emptyList()
        else suggestions.filter { it.contains(value, ignoreCase = true) && !it.equals(value, ignoreCase = true) }
            .take(8)
    }
    ExposedDropdownMenuBox(
        expanded = expanded && matches.isNotEmpty(),
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        val focused by interactionSource.collectIsFocusedAsState()
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            label = { FieldLabel(label, floated = focused || value.isNotEmpty()) },
            singleLine = true,
            trailingIcon = if (value.isNotEmpty()) {
                {
                    ClearFieldButton(onClick = {
                        onValueChange("")
                        expanded = false
                    })
                }
            } else {
                null
            },
            textStyle = FieldTextStyle,
            colors = foodioFieldColors(),
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
        )
        if (matches.isNotEmpty()) {
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                matches.forEach { suggestion ->
                    DropdownMenuItem(
                        text = { Text(suggestion) },
                        onClick = {
                            onValueChange(suggestion)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
