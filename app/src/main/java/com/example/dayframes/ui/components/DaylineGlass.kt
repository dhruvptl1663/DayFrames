package com.example.dayframes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dayframes.ui.theme.JournalColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/**
 * Figma "Glass" foundation (1 · Foundations → Glass Effect):
 *  fill white 8% · backdrop blur 28 · 1 px inner highlight (white 14%, y = 1) · hairline white 8%.
 *
 * Real backdrop blur comes from Haze. Content that should show through glass is marked with
 * [daylineHazeSource]; glass drawn on top of it passes the same [HazeState] (directly or through
 * [LocalDaylineHazeState]). Without a state the glass falls back to the flat Figma fill, which is
 * pixel-identical whenever the glass sits on the plain #070709 canvas.
 */
internal val LocalDaylineHazeState = staticCompositionLocalOf<HazeState?> { null }

@Composable
internal fun rememberDaylineHazeState(): HazeState = remember { HazeState() }

internal fun Modifier.daylineHazeSource(state: HazeState?): Modifier =
    if (state == null) this else hazeSource(state)

/** Fill + blur recipe for each Figma effect style. */
internal enum class DaylineGlassStyle(
    val fill: Color,
    val blur: Dp,
    val highlight: Boolean,
) {
    /** Glass/Card — white 8%, blur 28. Chips, pills, icon buttons, glass panels. */
    Card(Color.White.copy(alpha = 0.08f), 28.dp, true),

    /** Glass/Bar — #141416, blur 40, drop shadow y12 r32 black 45%. Tab bar, floating bars. */
    Bar(JournalColors.bgRaised, 40.dp, true),

    /** Black 60% + blur 28 — pills that sit directly on photos/video ("3 today", "0:08"). */
    OverMedia(Color.Black.copy(alpha = 0.60f), 28.dp, true),
}

/**
 * Applies the Figma glass recipe to any element: optional drop shadow, clip, backdrop blur (or the
 * flat fill fallback), hairline border and the 1 px top inner highlight.
 */
internal fun Modifier.daylineGlass(
    shape: Shape,
    style: DaylineGlassStyle = DaylineGlassStyle.Card,
    hazeState: HazeState? = null,
    fill: Color = style.fill,
    borderColor: Color = JournalColors.strokeHairline,
    highlight: Boolean = style.highlight,
): Modifier {
    val base = if (style == DaylineGlassStyle.Bar) {
        dropShadow(shape, Color.Black.copy(alpha = 0.45f), offsetY = 12.dp, blur = 32.dp)
    } else {
        this
    }
    val blurred = if (hazeState != null) {
        base.clip(shape).hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = JournalColors.bgBase,
                tint = HazeTint(fill),
                blurRadius = style.blur,
                noiseFactor = 0f,
                fallbackTint = HazeTint(fill.compositeFallback()),
            ),
        )
    } else {
        base.clip(shape).background(fill)
    }
    return blurred
        .then(if (borderColor.alpha > 0f) Modifier.border(1.dp, borderColor, shape) else Modifier)
        .then(if (highlight) Modifier.topInnerHighlight(JournalColors.glassInnerHighlight, shape) else Modifier)
}

/** Fallback tint when blur is unavailable (API < 31): keep glass readable over media. */
private fun Color.compositeFallback(): Color =
    if (alpha < 0.3f) Color(0xFF1A1A1D).copy(alpha = 0.92f) else this

/**
 * Figma drop shadow (offset + blur radius, no spread) drawn with a real blurred shadow layer instead
 * of Material elevation, so Elevation/Raised, Elevation/Stack and Glass/Bar match the file.
 */
internal fun Modifier.dropShadow(
    shape: Shape = RectangleShape,
    color: Color = Color.Black.copy(alpha = 0.55f),
    offsetX: Dp = 0.dp,
    offsetY: Dp = 8.dp,
    blur: Dp = 24.dp,
): Modifier = drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    val paint = Paint()
    paint.asFrameworkPaint().apply {
        isAntiAlias = true
        this.color = android.graphics.Color.TRANSPARENT
        setShadowLayer(
            (blur.toPx() / 2f).coerceAtLeast(0.01f),
            offsetX.toPx(),
            offsetY.toPx(),
            color.toArgb(),
        )
    }
    val path = Path().apply { addOutline(outline) }
    drawIntoCanvas { canvas -> canvas.drawPath(path, paint) }
}

/**
 * Figma Glass inner shadow: white 14% at y = 1, radius 0 — a 1 px highlight that follows the top
 * edge of the shape (including its rounded corners).
 */
internal fun Modifier.topInnerHighlight(
    color: Color,
    shape: Shape = RectangleShape,
): Modifier = drawWithHighlight(color, shape)

private fun Modifier.drawWithHighlight(color: Color, shape: Shape): Modifier =
    drawWithContent {
        drawContent()
        val stroke = 1.dp.toPx()
        val outline = shape.createOutline(size, layoutDirection, this)
        val outer = Path().apply { addOutline(outline) }
        // Same outline moved down by 1 px; the sliver between them is the inner top highlight.
        val inner = Path().apply {
            addOutline(outline)
            translate(androidx.compose.ui.geometry.Offset(0f, stroke))
        }
        val sliver = Path().apply {
            op(outer, inner, androidx.compose.ui.graphics.PathOperation.Difference)
        }
        val clipped = Path().apply {
            op(sliver, Path().apply {
                addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height / 2f))
            }, androidx.compose.ui.graphics.PathOperation.Intersect)
        }
        drawPath(clipped, color)
    }
