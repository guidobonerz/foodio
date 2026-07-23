package de.drazil.foodio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import de.drazil.foodio.R
import de.drazil.foodio.data.model.MeasurementUnit
import de.drazil.foodio.data.remote.ScannedProduct
import de.drazil.foodio.ui.common.formatQuantity
import de.drazil.foodio.ui.theme.Dimens

/**
 * Bestätigungs-Sheet nach einem Barcode-Scan: zeigt alle Details, die die
 * Produktdatenbank liefert (Bild, Marke, Gebinde, Nutri-Score, Zutaten …),
 * bevor der Nutzer das Produkt übernimmt – wahlweise in den Einkaufswagen
 * ([onAddToShopping]) oder in den Vorrat ([onAddToPantry]). Wischen/Abbrechen
 * verwirft den Scan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannedProductSheet(
    product: ScannedProduct,
    onAddToShopping: () -> Unit,
    onAddToPantry: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = Dimens.ScreenPadding),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (product.imageUrl != null) {
                    AsyncImage(
                        model = product.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.size(Dimens.ScreenPadding))
                }
                Column {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (product.brand != null) {
                        Text(
                            text = product.brand,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(Dimens.FieldGap))

            // Was beim Übernehmen tatsächlich verbucht wird (Fallback: 1 Stück).
            val bookedQuantity =
                "${formatQuantity(product.quantity ?: 1.0)} " +
                    stringResource((product.unit ?: MeasurementUnit.STUECK).labelRes)
            DetailRow(stringResource(R.string.scan_field_parsed), bookedQuantity)
            // Non-Food-Vermutung (Produkttyp/Kategorien der Datenbank) – der
            // Artikel landet damit im Non-Food-Abschnitt der Ziel-Liste.
            if (product.isLikelyNonFood) {
                DetailRow(stringResource(R.string.scan_field_type), stringResource(R.string.scan_type_non_food))
            }
            product.rawQuantity?.let { DetailRow(stringResource(R.string.scan_field_package), it) }
            product.nutriScore?.let { DetailRow(stringResource(R.string.scan_field_nutriscore), it) }
            product.categories?.let { DetailRow(stringResource(R.string.scan_field_categories), it) }
            product.labels?.let { DetailRow(stringResource(R.string.scan_field_labels), it) }
            product.stores?.let { DetailRow(stringResource(R.string.scan_field_stores), it) }
            product.ingredients?.let { DetailRow(stringResource(R.string.scan_field_ingredients), it, maxLines = 4) }
            DetailRow(stringResource(R.string.scan_field_barcode), product.barcode)

            Spacer(Modifier.height(Dimens.FieldGap))
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SmallGap)) {
                PrimaryButton(
                    text = stringResource(R.string.scan_add_to_shopping),
                    onClick = onAddToShopping,
                    icon = painterResource(R.drawable.ic_add_shopping_cart),
                    modifier = Modifier.fillMaxWidth(),
                )
                PrimaryButton(
                    text = stringResource(R.string.scan_add_to_pantry),
                    onClick = onAddToPantry,
                    icon = painterResource(R.drawable.ic_kitchen),
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    }
}

/** Eine Detailzeile „Beschriftung – Wert"; lange Werte werden abgeschnitten. */
@Composable
private fun DetailRow(label: String, value: String, maxLines: Int = 2) {
    Column(Modifier.fillMaxWidth().padding(vertical = Dimens.TinyGap)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
