package de.drazil.foodio.ui.scan

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import com.journeyapps.barcodescanner.DefaultDecoderFactory
import de.drazil.foodio.R
import de.drazil.foodio.ui.components.FoodioScaffold
import de.drazil.foodio.ui.theme.Dimens

/** Produkt-Codes (EAN-8/13, UPC-A/E) für den Barcode-Scan der Bottom-Bar. */
val ProductBarcodeFormats = listOf(
    BarcodeFormat.EAN_13,
    BarcodeFormat.EAN_8,
    BarcodeFormat.UPC_A,
    BarcodeFormat.UPC_E,
)

/** Nur QR-Codes für den Rezept-Import. */
val QrCodeFormats = listOf(BarcodeFormat.QR_CODE)

/**
 * Kamera-Scanner als reguläres App-Panel (Top-Bar mit Titel und Zurück-Pfeil)
 * statt der Vollbild-Activity der zxing-Bibliothek. Bettet deren
 * [DecoratedBarcodeView] per [AndroidView] ein, holt bei Bedarf die
 * Kamera-Berechtigung und meldet den ersten Treffer über [onResult].
 *
 * Die Kamera folgt dem Lebenszyklus (resume/pause), damit sie beim Verlassen
 * des Panels wieder freigegeben wird. [formats] grenzt die erkannten Code-Arten
 * ein (siehe [ProductBarcodeFormats] / [QrCodeFormats]).
 */
@Composable
fun ScannerScreen(
    title: String,
    prompt: String,
    formats: List<BarcodeFormat>,
    onResult: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    FoodioScaffold(title = title, onBack = onBack) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            if (hasPermission) {
                // Der erste Treffer schließt das Panel; ein Guard verhindert,
                // dass ein zweiter Callback erneut navigiert.
                var handled by remember { mutableStateOf(false) }
                val barcodeView = remember {
                    DecoratedBarcodeView(context).apply {
                        this.barcodeView.decoderFactory = DefaultDecoderFactory(formats)
                        setStatusText(prompt)
                    }
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> barcodeView.resume()
                            Lifecycle.Event.ON_PAUSE -> barcodeView.pause()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    barcodeView.decodeSingle(object : BarcodeCallback {
                        override fun barcodeResult(result: BarcodeResult) {
                            if (handled) return
                            handled = true
                            onResult(result.text)
                        }
                    })
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        barcodeView.pause()
                    }
                }

                AndroidView(
                    factory = { barcodeView },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = stringResource(R.string.scan_camera_permission),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(Dimens.ScreenPadding),
                )
            }
        }
    }
}
