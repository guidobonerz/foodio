package de.drazil.foodio.util

import android.content.Context
import java.io.File

/**
 * Speichert Bilder im app-internen Speicher (`filesDir/images/`) und gibt einen
 * **relativen** Pfad zurück, der in der DB abgelegt wird (siehe docs/images.md).
 * Nur der Pfad landet in der Datenbank, nie die Bilddaten selbst.
 */
object ImageStore {

    private const val DIR = "images"

    /** Verzeichnis `filesDir/images`, bei Bedarf angelegt. */
    private fun imagesDir(context: Context): File =
        File(context.filesDir, DIR).apply { if (!exists()) mkdirs() }

    /**
     * Schreibt [bytes] als JPG für das Rezept [recipeId] und gibt den relativen
     * Pfad (`images/recipe_<id>_<timestamp>.jpg`) zurück. Der [timestamp]
     * verhindert Kollisionen bei mehreren Importen desselben Rezepts.
     */
    fun saveRecipeImage(
        context: Context,
        recipeId: Long,
        bytes: ByteArray,
        timestamp: Long = System.currentTimeMillis(),
    ): String {
        val fileName = "recipe_${recipeId}_$timestamp.jpg"
        File(imagesDir(context), fileName).writeBytes(bytes)
        return "$DIR/$fileName"
    }

    /** Absolute Datei zu einem gespeicherten relativen Pfad (für Coil/Anzeige). */
    fun resolve(context: Context, relativePath: String): File =
        File(context.filesDir, relativePath)

    /** Entfernt die Bilddatei zu einem relativen Pfad (z. B. beim Löschen). */
    fun delete(context: Context, relativePath: String?) {
        if (relativePath.isNullOrBlank()) return
        resolve(context, relativePath).takeIf { it.exists() }?.delete()
    }
}
