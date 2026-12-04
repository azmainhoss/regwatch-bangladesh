package com.amarcircular.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val BrandGreen = Color(0xFF225E48)
val BrandGold = Color(0xFFF2C230)
val BrandSage = Color(0xFF9DC3AE)

private val Light = lightColorScheme(
    primary = BrandGreen, onPrimary = Color.White,
    primaryContainer = Color(0xFFD3EBDF), onPrimaryContainer = Color(0xFF0B3626),
    secondary = Color(0xFF4E6359), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2EDE7), onSecondaryContainer = Color(0xFF16261F),
    tertiary = Color(0xFF7A5C00), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE08A), onTertiaryContainer = Color(0xFF261A00),
    background = Color(0xFFF6F8F7), onBackground = Color(0xFF161E1B),
    surface = Color(0xFFF6F8F7), onSurface = Color(0xFF161E1B),
    surfaceVariant = Color(0xFFDCE5E0), onSurfaceVariant = Color(0xFF48544F),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF0F4F2),
    surfaceContainer = Color(0xFFEAF0ED), surfaceContainerHigh = Color(0xFFE4EBE7),
    surfaceContainerHighest = Color(0xFFDEE6E2),
    outline = Color(0xFF75827C), outlineVariant = Color(0xFFC5D0CA),
    error = Color(0xFFB3261E),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8FD0B1), onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF1C4C3A), onPrimaryContainer = Color(0xFFB4EDD0),
    secondary = Color(0xFFB4CBC0), onSecondary = Color(0xFF1F352C),
    secondaryContainer = Color(0xFF2B3B34), onSecondaryContainer = Color(0xFFD0E7DC),
    tertiary = Color(0xFFF2C230), onTertiary = Color(0xFF3F2E00),
    tertiaryContainer = Color(0xFF5B4400), onTertiaryContainer = Color(0xFFFFE08A),
    background = Color(0xFF111715), onBackground = Color(0xFFE1E7E4),
    surface = Color(0xFF111715), onSurface = Color(0xFFE1E7E4),
    surfaceVariant = Color(0xFF3F4945), onSurfaceVariant = Color(0xFFBEC9C3),
    surfaceContainerLowest = Color(0xFF0C110F), surfaceContainerLow = Color(0xFF171E1B),
    surfaceContainer = Color(0xFF1B2320), surfaceContainerHigh = Color(0xFF252D2A),
    surfaceContainerHighest = Color(0xFF303835),
    outline = Color(0xFF88938E), outlineVariant = Color(0xFF3F4945),
)

/** Status colours that are not Material roles: in force, changed, ended. */
@Immutable
data class StatusColors(val ok: Color, val warn: Color, val bad: Color, val forYou: Color = Color(0xFF2F6FDE))

val LocalStatus = staticCompositionLocalOf { StatusColors(Color(0xFF1E8A5A), Color(0xFFB7791F), Color(0xFFB3261E)) }

@Composable
fun AmarTheme(theme: String, content: @Composable () -> Unit) {
    val dark = when (theme) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
    val status = if (dark) StatusColors(Color(0xFF6FD3A2), Color(0xFFF2C230), Color(0xFFFF8A80), Color(0xFF8AB4F8))
    else StatusColors(Color(0xFF1E8A5A), Color(0xFFA86A10), Color(0xFFB3261E), Color(0xFF2F6FDE))
    // Status and navigation bar icons follow the app's theme, not the phone's.
    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) androidx.compose.runtime.SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalStatus provides status) {
        MaterialTheme(
            colorScheme = if (dark) Dark else Light,
            shapes = Shapes(
                small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(24.dp),
            ),
            content = content,
        )
    }
}
