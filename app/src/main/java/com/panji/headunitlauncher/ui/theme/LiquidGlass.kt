package com.panji.headunitlauncher.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ambient radial light backdrop that gives translucent Liquid Glass surfaces
 * depth and refraction without expensive per-frame RenderEffect blurs.
 */
@Composable
fun LiquidGlassBackdrop(modifier: Modifier = Modifier) {
    val colors = LocalHeadunitColors.current
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        val w = size.width
        val h = size.height
        val radiusLg = maxOf(w, h) * 0.62f
        val radiusMd = maxOf(w, h) * 0.48f

        if (colors.isDark) {
            // Soft accent refraction from top-left
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(colors.accent.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.16f, h * 0.12f),
                    radius = radiusLg,
                ),
            )
            // Cool slate/blue depth glow bottom-right (behind floating dock)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1E3A5F).copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.78f),
                    radius = radiusLg,
                ),
            )
            // Faint specular overhead wash
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.05f), Color.Transparent),
                    center = Offset(w * 0.52f, h * 0.0f),
                    radius = radiusMd,
                ),
            )
        } else {
            // Frosted pearl ambient sky tint top-left
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(colors.accent.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.14f),
                    radius = radiusLg,
                ),
            )
            // Soft cool mist bottom-right
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF).copy(alpha = 0.72f), Color.Transparent),
                    center = Offset(w * 0.86f, h * 0.84f),
                    radius = radiusLg,
                ),
            )
        }
    }
}

/**
 * Lightweight frosted Liquid Glass surface: translucent diagonal gradient fill
 * paired with a specular top-left hairline rim.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    elevated: Boolean = false,
    accentTint: Color? = null,
    borderWidth: Dp = 0.9.dp,
): Modifier {
    val colors = LocalHeadunitColors.current
    val fillBrush = when {
        accentTint != null -> Brush.linearGradient(
            colors = if (colors.isDark) {
                listOf(
                    accentTint.copy(alpha = 0.24f),
                    accentTint.copy(alpha = 0.12f),
                )
            } else {
                listOf(
                    accentTint.copy(alpha = 0.20f),
                    accentTint.copy(alpha = 0.10f),
                )
            },
        )
        colors.isDark -> Brush.linearGradient(
            colors = if (elevated) {
                listOf(
                    Color(0xFF1F2430).copy(alpha = 0.72f),
                    Color(0xFF10131A).copy(alpha = 0.62f),
                )
            } else {
                listOf(
                    Color(0xFF171B24).copy(alpha = 0.68f),
                    Color(0xFF0A0C10).copy(alpha = 0.58f),
                )
            },
        )
        else -> Brush.linearGradient(
            colors = if (elevated) {
                listOf(
                    Color(0xFFFFFFFF).copy(alpha = 0.84f),
                    Color(0xFFEEF3F9).copy(alpha = 0.68f),
                )
            } else {
                listOf(
                    Color(0xFFFFFFFF).copy(alpha = 0.72f),
                    Color(0xFFE7EEF6).copy(alpha = 0.58f),
                )
            },
        )
    }

    val borderBrush = when {
        accentTint != null -> Brush.linearGradient(
            colors = listOf(
                accentTint.copy(alpha = if (colors.isDark) 0.65f else 0.55f),
                accentTint.copy(alpha = if (colors.isDark) 0.22f else 0.24f),
            ),
        )
        colors.isDark -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (elevated) 0.30f else 0.22f),
                Color.White.copy(alpha = 0.05f),
                Color.White.copy(alpha = 0.14f),
            ),
        )
        else -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                colors.cardBorder.copy(alpha = 0.55f),
                Color.White.copy(alpha = 0.70f),
            ),
        )
    }

    return this
        .clip(shape)
        .background(fillBrush)
        .border(width = borderWidth, brush = borderBrush, shape = shape)
}
