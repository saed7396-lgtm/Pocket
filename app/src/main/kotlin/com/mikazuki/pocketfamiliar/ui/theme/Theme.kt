package com.mikazuki.pocketfamiliar.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Pocket uses a neutral monochrome foundation. Hierarchy comes from contrast,
// surface elevation and tint strength rather than separate accent hues.
private val LightColors = lightColorScheme(
    primary = Color(0xFF55545A), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6E5E9), onPrimaryContainer = Color(0xFF242328),
    secondary = Color(0xFF66656B), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECEBED), onSecondaryContainer = Color(0xFF29282D),
    tertiary = Color(0xFF77767C), onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF5F5F6), onBackground = Color(0xFF1D1D20),
    surface = Color(0xFFFCFCFD), onSurface = Color(0xFF1D1D20),
    surfaceVariant = Color(0xFFE9E9EB), onSurfaceVariant = Color(0xFF505055),
    outline = Color(0xFF77777D), outlineVariant = Color(0xFFD0D0D4),
    error = Color(0xFF66666B),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFD0CFD5), onPrimary = Color(0xFF29282D),
    primaryContainer = Color(0xFF45444A), onPrimaryContainer = Color(0xFFF0EFF3),
    secondary = Color(0xFFBDBCC2), onSecondary = Color(0xFF29282D),
    secondaryContainer = Color(0xFF3A393F), onSecondaryContainer = Color(0xFFE7E6EB),
    tertiary = Color(0xFFA9A8AE), onTertiary = Color(0xFF29282D),
    background = Color(0xFF121214), onBackground = Color(0xFFEAE9ED),
    surface = Color(0xFF1B1B1F), onSurface = Color(0xFFEAE9ED),
    surfaceVariant = Color(0xFF2A2A2F), onSurfaceVariant = Color(0xFFC7C6CC),
    outline = Color(0xFF929197), outlineVariant = Color(0xFF49484E),
    error = Color(0xFFC7C6CC),
)

@Composable
fun PocketFamiliarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                @Suppress("DEPRECATION")
                window.statusBarColor = colorScheme.surface.toArgb()
            }
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
