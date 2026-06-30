package de.drazil.foodio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import de.drazil.foodio.ui.FoodioApp
import de.drazil.foodio.ui.theme.FoodioTheme

/**
 * Einstiegs-Activity. Hostet die gesamte Compose-UI (Navigation + Bottom-Bar).
 * Android 16 erzwingt Edge-to-Edge (siehe docs/tech-stack.md); das Scaffold der
 * Screens verarbeitet die System-Insets.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FoodioTheme {
                FoodioApp()
            }
        }
    }
}
