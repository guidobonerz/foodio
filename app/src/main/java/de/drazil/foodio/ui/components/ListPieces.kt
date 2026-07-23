package de.drazil.foodio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.drazil.foodio.R
import de.drazil.foodio.ui.theme.BrandBlue
import de.drazil.foodio.ui.theme.BrandOrange
import de.drazil.foodio.ui.theme.Dimens

/** Abschnittsüberschrift in Listen (vormals item_section_header.xml). */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier
            .fillMaxWidth()
            .padding(Dimens.ScreenPadding),
    )
}

/**
 * Unterüberschrift „Non-Food" innerhalb einer Liste bzw. Shop-Gruppe – trennt
 * die Non-Food-Artikel von den Lebensmitteln darüber.
 */
@Composable
fun NonFoodHeader(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.section_non_food),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.TinyGap),
    )
}

/** Zentrierter Leerzustand mit Titel + Untertitel. */
@Composable
fun EmptyState(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Dimens.SectionGap),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Dimens.SmallGap),
        )
    }
}

/** Checkbox im Marken-Look (vormals @drawable/check_btn): blau/orange. */
@Composable
fun FoodioCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Checkbox(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = CheckboxDefaults.colors(
            checkedColor = BrandBlue,
            checkmarkColor = BrandOrange,
            uncheckedColor = BrandBlue,
        ),
    )
}
