package com.example.dayframes.ui.theme

import androidx.compose.foundation.background
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.colorResource
import com.example.dayframes.R

@Immutable
object JournalColors {
    // Dayline Figma Foundation tokens
    val bgBase = Color(0xFF070709)
    val bgRaised = Color(0xFF141416)
    val bgCard = Color(0xFF1C1C1F)
    val bgControl = Color(0xFF2C2C30)
    val bgGlass = Color(0x14FFFFFF)          // white 8%
    val bgGlassStrong = Color(0x1FFFFFFF)    // white 12%
    val bgGlassPressed = Color(0x29FFFFFF)   // white 16%
    val bgInverse = Color(0xFFFFFFFF)
    val bgScrim = Color(0x99000000)          // black 60%

    val strokeHairline = Color(0x14FFFFFF)   // white 8%
    val strokeStrong = Color(0x29FFFFFF)     // white 16%
    val glassInnerHighlight = Color(0x24FFFFFF) // white 14% top 1px highlight

    val textPrimary = Color(0xFFFFFFFF)
    val textSecondary = Color(0xFFA1A1A6)
    val textTertiary = Color(0xFF8E8E93)
    val textIdle = Color(0x73FFFFFF)         // white 45%
    val textOnLight = Color(0xFF070709)

    val accentAmber = Color(0xFFF5C16C)
    val accentAmberSoft = Color(0x33F5C16C)  // amber 20%
    val statusDanger = Color(0xFFFF453A)

    // Backward-compatible aliases mapped to Dayline palette
    val paper = Color(0xFFF3ECE0)
    val inkOnPaper = Color(0xFF1E1A20)
    val mutedText = textSecondary
    val homeCanvas = bgBase
    val homePill = bgRaised
    val homeCard = bgCard
    val homeCardBorder = strokeHairline
    val homeDivider = strokeHairline
    val homeSecondary = textSecondary
    val homeInactiveIcon = textIdle
    val homeSheet = bgRaised
    val glassSurface = bgGlass
    val glassBorder = strokeHairline
    val accentRed = statusDanger
}

private val AmbientGlowTint = Color(0xFFC7A476)

internal fun Modifier.ambientScreenBackground(baseColor: Color = JournalColors.bgBase): Modifier =
    background(baseColor).topAmbientGlow(strength = 0.22f)

internal fun Modifier.topAmbientGlow(strength: Float): Modifier = drawWithCache {
    val glow = Brush.radialGradient(
        0f to AmbientGlowTint.copy(alpha = strength),
        0.32f to AmbientGlowTint.copy(alpha = strength * 0.64f),
        0.74f to AmbientGlowTint.copy(alpha = strength * 0.12f),
        1f to AmbientGlowTint.copy(alpha = 0f),
        center = Offset(size.width / 2f, -size.width * 0.10f),
        radius = minOf(size.width * 0.78f, size.height * 0.85f).coerceAtLeast(1f),
    )
    onDrawBehind {
        scale(scaleX = 1f, scaleY = 0.68f, pivot = Offset.Zero) {
            drawRect(glow)
        }
    }
}

@Composable
internal fun journalColorScheme(): ColorScheme {
    // Shared with the Android window so the launch background matches the first frame.
    val canvas = colorResource(R.color.dayframes_canvas)
    val accent = colorResource(R.color.dayframes_accent)
    return remember(canvas, accent) {
        darkColorScheme(
            primary = accent,
            onPrimary = JournalColors.textOnLight,
            primaryContainer = JournalColors.accentAmberSoft,
            onPrimaryContainer = accent,
            inversePrimary = Color(0xFF7D5817),
            secondary = JournalColors.textSecondary,
            onSecondary = JournalColors.bgBase,
            secondaryContainer = JournalColors.bgCard,
            onSecondaryContainer = JournalColors.textPrimary,
            tertiary = JournalColors.paper,
            onTertiary = JournalColors.inkOnPaper,
            tertiaryContainer = Color(0xFF342E25),
            onTertiaryContainer = JournalColors.paper,
            background = canvas,
            onBackground = JournalColors.textPrimary,
            surface = JournalColors.bgRaised,
            onSurface = JournalColors.textPrimary,
            surfaceVariant = JournalColors.bgCard,
            onSurfaceVariant = JournalColors.textSecondary,
            surfaceDim = canvas,
            surfaceBright = JournalColors.bgControl,
            surfaceContainerLowest = canvas,
            surfaceContainerLow = JournalColors.bgRaised,
            surfaceContainer = JournalColors.bgCard,
            surfaceContainerHigh = JournalColors.bgControl,
            surfaceContainerHighest = Color(0xFF38383D),
            surfaceTint = accent,
            inverseSurface = JournalColors.bgInverse,
            inverseOnSurface = JournalColors.textOnLight,
            error = JournalColors.statusDanger,
            onError = Color(0xFF2B0002),
            errorContainer = Color(0xFF5E1110),
            onErrorContainer = Color(0xFFFFDAD6),
            outline = JournalColors.textTertiary,
            outlineVariant = JournalColors.strokeHairline,
            scrim = JournalColors.bgScrim,
        )
    }
}
