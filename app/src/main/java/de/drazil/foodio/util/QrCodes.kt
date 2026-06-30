package de.drazil.foodio.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Erzeugt QR-Code-Bitmaps aus Text (z. B. dem JSON eines einzelnen Rezepts, um es
 * auf ein anderes Gerät zu übertragen). Nutzt ZXing rein lokal; gibt `null`
 * zurück, wenn der Inhalt zu groß für einen QR-Code ist (dann muss der Aufrufer
 * z. B. auf den JSON-Export ausweichen).
 */
object QrCodes {

    fun encode(content: String, sizePx: Int = 768): Bitmap? = runCatching {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }.getOrNull()
}
