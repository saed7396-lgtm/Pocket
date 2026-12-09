package com.mikazuki.pocketfamiliar.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card as MaterialCard
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

val LocalPocketHazeState = staticCompositionLocalOf<HazeState?> { null }

@Composable
fun rememberPocketGlassStyle(): HazeStyle {
    val dark = isSystemInDarkTheme()
    val surface = MaterialTheme.colorScheme.surface
    val accent = MaterialTheme.colorScheme.primary
    return remember(dark, surface, accent) {
        HazeStyle(
            backgroundColor = surface.copy(alpha = if (dark) 0.26f else 0.20f),
            tint = HazeTint(
                if (dark) Color(0xFFCAD5FF).copy(alpha = 0.11f)
                else Color.White.copy(alpha = 0.20f),
            ),
            blurRadius = 34.dp,
            noiseFactor = 0.10f,
            fallbackTint = HazeTint(
                if (dark) Color(0xFF171724).copy(alpha = 0.90f)
                else Color(0xFFF8F7FF).copy(alpha = 0.90f),
            ),
        )
    }
}

@Composable
fun ProvidePocketGlass(
    state: HazeState,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalPocketHazeState provides state, content = content)
}

@Composable
fun Modifier.pocketGlassBackdrop(state: HazeState): Modifier {
    val dark = isSystemInDarkTheme()
    val background = if (dark) Color(0xFF10111B) else Color(0xFFF5F4FC)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    return this
        .drawBehind {
            drawRect(
                Brush.linearGradient(
                    listOf(
                        background,
                        if (dark) Color(0xFF211B32) else Color(0xFFECEBFA),
                        if (dark) Color(0xFF111D2A) else Color(0xFFE7F4F1),
                    ),
                ),
            )
            drawAmbientGlow(
                center = Offset(size.width * 0.88f, size.height * 0.10f),
                radius = size.maxDimension * 0.78f,
                color = primary.copy(alpha = if (dark) 0.20f else 0.15f),
            )
            drawAmbientGlow(
                center = Offset(size.width * 0.04f, size.height * 0.66f),
                radius = size.maxDimension * 0.62f,
                color = secondary.copy(alpha = if (dark) 0.13f else 0.11f),
            )
        }
        .hazeSource(state = state)
}

private fun DrawScope.drawAmbientGlow(center: Offset, radius: Float, color: Color) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color, color.copy(alpha = color.alpha * 0.30f), Color.Transparent),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    border: BorderStroke? = null,
    colors: CardColors? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val hazeState = LocalPocketHazeState.current
    val style = rememberPocketGlassStyle()
    val dark = isSystemInDarkTheme()
    val shapeBorder = remember(dark) {
        Brush.linearGradient(
            if (dark) {
                listOf(
                    Color.White.copy(alpha = 0.38f),
                    Color.White.copy(alpha = 0.08f),
                    Color(0xFFB9C8FF).copy(alpha = 0.22f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color.White.copy(alpha = 0.28f),
                    Color(0xFF9B8BD0).copy(alpha = 0.20f),
                )
            },
        )
    }
    val glassFill = remember(dark) {
        Brush.linearGradient(
            if (dark) {
                listOf(
                    Color(0xFF343247).copy(alpha = 0.52f),
                    Color(0xFF202333).copy(alpha = 0.34f),
                    Color(0xFF25243A).copy(alpha = 0.44f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.70f),
                    Color(0xFFF9F8FF).copy(alpha = 0.43f),
                    Color(0xFFE9F0FF).copy(alpha = 0.48f),
                )
            },
        )
    }
    val glassModifier = modifier
        .shadow(12.dp, shape, clip = false)
        .clip(shape)
        .then(
            if (hazeState != null && !LocalInspectionMode.current) {
                Modifier.hazeEffect(state = hazeState, style = style)
            } else {
                Modifier
            },
        )
        .background(glassFill, shape)
        .border(BorderStroke(1.dp, shapeBorder), shape)

    MaterialCard(
        modifier = glassModifier,
        shape = shape,
        border = border,
        colors = colors ?: CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        content = content,
    )
}
