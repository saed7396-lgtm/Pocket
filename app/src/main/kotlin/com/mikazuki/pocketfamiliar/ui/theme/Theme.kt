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

private val LightColors = lightColorScheme(
    primary = Color(0xFF6550A8), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE9E0FF), onPrimaryContainer = Color(0xFF25134F),
    secondary = Color(0xFF397D70), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8F2E9), onSecondaryContainer = Color(0xFF102F29),
    tertiary = Color(0xFF95651F), onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF7F5FA), onBackground = Color(0xFF1D1A24),
    surface = Color(0xFFFFFBFF), onSurface = Color(0xFF1D1A24),
    surfaceVariant = Color(0xFFECE7F2), onSurfaceVariant = Color(0xFF494451),
    outline = Color(0xFF7B7484), outlineVariant = Color(0xFFD0CAD8), error = Color(0xFFBA1A1A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFCAB8FF), onPrimary = Color(0xFF34205F),
    primaryContainer = Color(0xFF49377A), onPrimaryContainer = Color(0xFFECE4FF),
    secondary = Color(0xFF9ADBCB), onSecondary = Color(0xFF123A32),
    secondaryContainer = Color(0xFF28564B), onSecondaryContainer = Color(0xFFB9F0E0),
    tertiary = Color(0xFFFFD18B), onTertiary = Color(0xFF4E3507),
    background = Color(0xFF121018), onBackground = Color(0xFFEAE5F0),
    surface = Color(0xFF1B1822), onSurface = Color(0xFFEAE5F0),
    surfaceVariant = Color(0xFF2A2633), onSurfaceVariant = Color(0xFFCBC4D4),
    outline = Color(0xFF958DA0), outlineVariant = Color(0xFF494451), error = Color(0xFFFFB4AB),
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
