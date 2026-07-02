package de.drazil.foodio

import com.journeyapps.barcodescanner.CaptureActivity

/**
 * Scan-Activity für den QR-Import im **Hochformat**. Die von
 * zxing-android-embedded mitgelieferte [CaptureActivity] ist im Manifest der
 * Bibliothek auf Querformat festgelegt; diese Ableitung wird im eigenen
 * Manifest mit `screenOrientation="portrait"` registriert und über
 * `ScanOptions.setCaptureActivity` verwendet.
 */
class PortraitCaptureActivity : CaptureActivity()
