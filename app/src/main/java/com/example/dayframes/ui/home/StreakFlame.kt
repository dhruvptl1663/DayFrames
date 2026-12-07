package com.example.dayframes.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

private const val FlameCycleMillis = 16_000
private const val FlareStartSeconds = 2.4f
private const val FlameViewport = 36f
private val FlameBase = Offset(17f, 31f)
private val Amber = Color(0xFFFFA049)
private val SparkGold = Color(0xFFFFD585)

@Composable
internal fun StreakFlame(
    modifier: Modifier = Modifier,
    celebrationTime: State<Float>? = null,
) {
    val animated = motionEnabled() && celebrationTime == null
    val elapsed = if (animated) {
        rememberInfiniteTransition(label = "Streak flame").animateFloat(
            initialValue = 0f,
            targetValue = FlameCycleMillis / 1_000f,
            animationSpec = infiniteRepeatable(tween(FlameCycleMillis, easing = LinearEasing)),
            label = "Flame cycle",
        )
    } else {
        null
    }

    Spacer(
        modifier
            .size(FlameViewport.dp)
            .drawWithCache {
                val silhouette = Path().apply {
                    moveTo(17.6f, 7.6f)
                    cubicTo(18.6f, 12.6f, 25.7f, 14.6f, 26.6f, 21.7f)
                    cubicTo(27.8f, 27.6f, 23.5f, 31.7f, 17.4f, 31.7f)
                    cubicTo(11.1f, 31.7f, 7.2f, 28f, 7.5f, 22.7f)
                    cubicTo(7.7f, 19.8f, 9.2f, 17.4f, 11.6f, 15.5f)
                    cubicTo(11.7f, 18.4f, 12.9f, 19.7f, 14.2f, 19.8f)
                    cubicTo(12.2f, 15.2f, 14f, 11.3f, 17.6f, 7.6f)
                    close()
                }
                val core = Path().apply {
                    moveTo(18.5f, 17.2f)
                    cubicTo(19.1f, 21f, 23.1f, 22.9f, 22.5f, 26.4f)
                    cubicTo(22.1f, 29.2f, 19.9f, 30.7f, 17.3f, 30.7f)
                    cubicTo(14f, 30.7f, 11.8f, 28.4f, 12.8f, 25.3f)
                    cubicTo(13.4f, 23.6f, 14.8f, 22.5f, 15.5f, 21.6f)
                    cubicTo(15.4f, 23.1f, 16f, 24.3f, 16.8f, 24.6f)
                    cubicTo(16.5f, 21.9f, 17.2f, 19.6f, 18.5f, 17.2f)
                    close()
                }
                val shellPaint = Brush.verticalGradient(
                    0f to SparkGold,
                    0.42f to Amber,
                    1f to Color(0xFFFF613D),
                    startY = 7.6f,
                    endY = 31.7f,
                )
                val corePaint = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFF1C4), Color(0xFFFFBB63)),
                    startY = 17f,
                    endY = 31f,
                )
                val glow = Brush.radialGradient(
                    colors = listOf(Amber.copy(alpha = 0.40f), Color.Transparent),
                    center = Offset(17f, 23f),
                    radius = 17f,
                )

                onDrawBehind {
                    val time = elapsed?.value ?: 0f
                    val celebration = celebrationTime?.value
                    val warmth = celebration?.let { streakBeat(it, 0.35f, 0.73f) } ?: 1f
                    val flareTime = celebration?.let { it - 0.26f } ?: (time - FlareStartSeconds)
                    val flare = flareHeight(flareTime)
                    val flicker = if (animated) 0.65f * wave(time / 1.6f) + 0.35f * wave(time) else 0f
                    val lean = if (animated) wave(time / 2f) * 3.5f else 0f
                    val unit = size.minDimension / FlameViewport

                    withTransform({ scale(unit, unit, pivot = Offset.Zero) }) {
                        drawCircle(glow, radius = 17f, center = Offset(17f, 23f), alpha = warmth * (0.55f + 0.45f * flare))
                        if (animated) {
                            drawEmber(age = (time / 2f + 0.23f) % 1f, drift = -8f, rise = 15f, radius = 0.85f)
                            drawEmber(age = (time / 1.6f + 0.63f) % 1f, drift = 9f, rise = 13f, radius = 0.72f)
                            drawEmber(age = (time / 3.2f + 0.89f) % 1f, drift = 1f, rise = 16f, radius = 0.65f)

                            val burst = (flareTime - 0.27f) / 0.95f
                            drawEmber(age = burst, drift = -14f, rise = 16f, radius = 1.10f)
                            drawEmber(age = burst - 0.10f, drift = 13f, rise = 15f, radius = 0.95f)
                            drawEmber(age = burst - 0.20f, drift = -2f, rise = 17f, radius = 0.85f)
                        }
                        withTransform({
                            rotate(lean + 3f * flare, pivot = FlameBase)
                            scale(
                                scaleX = 1f - 0.10f * flare - 0.025f * flicker,
                                scaleY = 1f + 0.18f * flare + 0.045f * flicker,
                                pivot = FlameBase,
                            )
                        }) {
                            if (warmth < 1f) {
                                drawPath(silhouette, Color(0xFF454147))
                                drawPath(core, Color(0xFF706770))
                            }
                            drawPath(silhouette, shellPaint, alpha = warmth)
                            withTransform({ scale(1f, 1f + 0.06f * flicker, pivot = FlameBase) }) {
                                drawPath(core, corePaint, alpha = warmth)
                            }
                        }
                    }
                }
            },
    )
}

// Anticipation, quick lift, and a longer ease back into the idle flame.
private fun flareHeight(time: Float): Float = when {
    time < 0f -> 0f
    time < 0.20f -> -0.28f * FastOutSlowInEasing.transform(time / 0.20f)
    time < 0.46f -> -0.28f + 1.28f * FastOutSlowInEasing.transform((time - 0.20f) / 0.26f)
    time < 1.32f -> 1f - FastOutSlowInEasing.transform((time - 0.46f) / 0.86f)
    else -> 0f
}

private fun wave(cycles: Float): Float = sin(2f * PI.toFloat() * cycles)

private fun DrawScope.drawEmber(age: Float, drift: Float, rise: Float, radius: Float) {
    if (age <= 0f || age >= 1f) return

    val alpha = (sin(PI.toFloat() * age) * (1f - 0.42f * age)).coerceAtLeast(0f)
    val x = 17.2f + drift * age + 1.1f * wave(age * 0.65f)
    val y = 19f - rise * age
    val head = Offset(x, y)
    val sparkRadius = radius * (1f - 0.55f * age)
    drawLine(
        color = Amber.copy(alpha = alpha * 0.48f),
        start = Offset(x - drift * 0.08f, y + 2.7f * (1f - age)),
        end = head,
        strokeWidth = sparkRadius * 1.25f,
        cap = StrokeCap.Round,
    )
    drawCircle(SparkGold.copy(alpha = alpha), radius = sparkRadius, center = head)
}
