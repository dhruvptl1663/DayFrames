package com.example.dayframes.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

object DayFramesTheme {
    val colors = JournalColors
    val typography = DaylineTextStyles
    val memoryCaption = MemoryCaption
    val spacing = JournalSpacing
    val radii = JournalRadii
    val pillShape = CircleShape
    val minButtonHeight = 52.dp
    val minTouchTarget = 48.dp
}

@Immutable
object JournalSpacing {
    val space4 = 4.dp
    val space8 = 8.dp
    val space12 = 12.dp
    val space16 = 16.dp
    val space20 = 20.dp
    val space24 = 24.dp
    val space32 = 32.dp
    val space40 = 40.dp
    val space48 = 48.dp

    // Backward-compatible aliases
    val xxs = space4
    val xs = space8
    val sm = space12
    val md = space16
    val screenPadding = space20
    val sectionGap = space24
    val lg = space32
}

@Immutable
object JournalRadii {
    val sm = 12.dp
    val md = 20.dp
    val lg = 28.dp
    val xl = 32.dp
    val full = 999.dp
}

private val JournalShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(JournalRadii.sm),
    medium = RoundedCornerShape(JournalRadii.md),
    large = RoundedCornerShape(JournalRadii.lg),
    extraLarge = RoundedCornerShape(JournalRadii.xl),
)

@Composable
fun DayFramesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = journalColorScheme(),
        typography = JournalTypography,
        shapes = JournalShapes,
        content = content,
    )
}
