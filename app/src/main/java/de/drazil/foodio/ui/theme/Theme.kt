package de.drazil.foodio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * App-Theme für Compose. Ersetzt das frühere `Theme.Foodio` (View-System) und
 * den ursprünglichen FoodioTheme. Die markentypischen Akzente Blau/Orange sind
 * fest hinterlegt, damit die App – unabhängig vom Hell/Dunkel-Modus – wie zuvor
 * aussieht. Die dunklen Eingabefelder werden in den Komponenten (FoodioTextField
 * etc.) umgesetzt.
 */
private val DarkColors = darkColorScheme(
    primary = BrandBlue,
    onPrimary = Black,
    secondary = BrandOrange,
    onSecondary = Black,
    tertiary = BrandOrange,
    error = BrandRed,
    background = SurfaceDark,
    onBackground = White,
    surface = SurfaceDark,
    onSurface = White,
    surfaceVariant = SurfaceDarkElevated,
    onSurfaceVariant = OnSurfaceMuted,
)

private val LightColors = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Black,
    secondary = BrandOrange,
    onSecondary = Black,
    tertiary = BrandOrange,
    error = BrandRed,
)

@Composable
fun FoodioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = FoodioTypography,
        content = content
    )
}
