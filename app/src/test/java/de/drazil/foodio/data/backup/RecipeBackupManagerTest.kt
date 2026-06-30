package de.drazil.foodio.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Schlüssel für die Duplikat-Erkennung beim JSON-Import. */
class RecipeBackupManagerTest {

    @Test
    fun `title key is trimmed and lowercased`() {
        assertEquals("spaghetti bolognese", RecipeBackupManager.normalizeTitle("  Spaghetti Bolognese "))
        // Gleicher Schlüssel trotz unterschiedlicher Schreibweise → Duplikat.
        assertEquals(
            RecipeBackupManager.normalizeTitle("LASAGNE"),
            RecipeBackupManager.normalizeTitle("lasagne"),
        )
    }

    @Test
    fun `blank title is not a duplicate key`() {
        assertNull(RecipeBackupManager.normalizeTitle("   "))
    }
}
