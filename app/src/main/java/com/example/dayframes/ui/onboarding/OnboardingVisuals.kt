package com.example.dayframes.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dayframes.ui.home.motionEnabled
import com.example.dayframes.ui.home.pressScale
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.InterFont
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

internal object OnboardingPalette {
    val WarmIvory = Color(0xFFF3ECE0)
    val WarmGold = Color(0xFFF5C478)
    val WarmGoldDeep = Color(0xFFE0A960)
    val WarmButtonTop = Color(0xFFFFF4DF)
    val WarmButtonBottom = Color(0xFFE7BA77)
    val DangerRed = Color(0xFFFF4D58)
    val DangerCrimson = Color(0xFFD92B3A)
    val LivingMint = Color(0xFF5CE0A0)
    val AshDot = Color(0xFF26262C)
    val BubbleSurface = Color(0xFF141418)
    val BubbleBorder = Color(0xFF292930)
}

internal enum class AvatarMood {
    Calm,
    Curious,
    Worried,
    Joyful,
}

private data class AccentSegment(val text: String, val highlighted: Boolean)

private fun parseAccentSegments(raw: String): List<AccentSegment> {
    val segments = mutableListOf<AccentSegment>()
    var idx = 0
    while (idx < raw.length) {
        val start = raw.indexOf("**", idx)
        if (start == -1) {
            segments += AccentSegment(raw.substring(idx), highlighted = false)
            break
        }
        if (start > idx) {
            segments += AccentSegment(raw.substring(idx, start), highlighted = false)
        }
        val end = raw.indexOf("**", start + 2)
        if (end == -1) {
            segments += AccentSegment(raw.substring(start + 2), highlighted = true)
            break
        }
        segments += AccentSegment(raw.substring(start + 2, end), highlighted = true)
        idx = end + 2
    }
    return segments
}

internal fun buildHighlightedText(
    raw: String,
    accentColor: Color,
    visibleChars: Int = Int.MAX_VALUE,
): AnnotatedString {
    val segments = parseAccentSegments(raw)
    return buildAnnotatedString {
        var remaining = visibleChars
        for (seg in segments) {
            if (remaining <= 0) break
            val take = min(remaining, seg.text.length)
            val slice = seg.text.substring(0, take)
            if (seg.highlighted) {
                pushStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold))
                append(slice)
                pop()
            } else {
                append(slice)
            }
            remaining -= take
        }
    }
}

@Composable
internal fun TypewriterText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    accentColor: Color = OnboardingPalette.WarmGold,
    fontSize: TextUnit = 24.sp,
    lineHeight: TextUnit = 31.sp,
    fontWeight: FontWeight = FontWeight.SemiBold,
    textAlign: TextAlign = TextAlign.Start,
    charDelayMs: Long = 22L,
    forceComplete: Boolean = false,
    onFinished: () -> Unit = {},
) {
    val animated = motionEnabled()
    val plainLength = remember(text) {
        parseAccentSegments(text).sumOf { it.text.length }
    }
    var visibleCount by remember(text, animated) {
        mutableIntStateOf(if (!animated || forceComplete) plainLength else 0)
    }

    LaunchedEffect(text, animated, forceComplete) {
        if (!animated || forceComplete) {
            visibleCount = plainLength
            onFinished()
            return@LaunchedEffect
        }
        visibleCount = 0
        for (i in 1..plainLength) {
            delay(charDelayMs)
            visibleCount = i
        }
        onFinished()
    }

    val annotated = remember(text, visibleCount, accentColor) {
        buildHighlightedText(text, accentColor, visibleCount)
    }

    Text(
        text = annotated,
        color = color,
        fontFamily = InterFont,
        fontWeight = fontWeight,
        fontSize = fontSize,
        lineHeight = lineHeight,
        letterSpacing = (-0.4).sp,
        textAlign = textAlign,
        modifier = modifier,
    )
}

private data class AmbientDust(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val speed: Float,
    val phase: Float,
    val warm: Boolean,
)

@Composable
internal fun AmbientMemoryParticles(
    tension: Float,
    modifier: Modifier = Modifier,
) {
    val animated = motionEnabled()
    val particles = remember {
        List(46) { i ->
            val seed = (i * 2654435761L).toInt()
            fun unit(shift: Int): Float = (((seed ushr shift) and 0xFF) / 255f)
            AmbientDust(
                xFrac = unit(0),
                yFrac = unit(8),
                radiusDp = 0.8f + unit(16) * 1.4f,
                speed = 0.35f + unit(24) * 0.65f,
                phase = unit(4) * (2f * PI.toFloat()),
                warm = i % 3 != 0,
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "AmbientDust")
    val clock by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "AmbientClock",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = if (animated) clock else 0f
        for (p in particles) {
            val dx = sin(t * p.speed + p.phase) * 10.dp.toPx()
            val dy = cos(t * p.speed * 0.8f + p.phase) * 14.dp.toPx()
            val x = p.xFrac * size.width + dx
            val y = p.yFrac * size.height + dy
            val baseColor = if (p.warm) OnboardingPalette.WarmGold else OnboardingPalette.WarmIvory
            val dotColor = lerp(baseColor, OnboardingPalette.DangerRed, tension.coerceIn(0f, 1f))
            val alpha = 0.10f + 0.16f * (0.5f + 0.5f * sin(t * 2f + p.phase))
            drawCircle(
                color = dotColor.copy(alpha = alpha),
                radius = p.radiusDp.dp.toPx(),
                center = Offset(x, y),
            )
        }
    }
}

@Composable
internal fun DayFramesApertureAvatar(
    mood: AvatarMood,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    showHalo: Boolean = false,
) {
    val animated = motionEnabled()
    val transition = rememberInfiniteTransition(label = "AvatarMotion")
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "AvatarBreath",
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "AvatarHaloSpin",
    )

    val bobOffset = if (animated) (breath - 0.5f) * 3.5f else 0f
    val accentColor by animateColorAsState(
        targetValue = when (mood) {
            AvatarMood.Worried -> OnboardingPalette.DangerRed
            AvatarMood.Joyful -> OnboardingPalette.WarmGold
            AvatarMood.Curious -> OnboardingPalette.WarmIvory
            AvatarMood.Calm -> OnboardingPalette.WarmGold
        },
        animationSpec = if (animated) tween(300) else snap(),
        label = "AvatarColor",
    )

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { translationY = bobOffset },
    ) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val minDim = min(this.size.width, this.size.height)

        if (showHalo) {
            val haloRadius = minDim * 0.48f
            val dotCount = 24
            rotate(if (animated) spin else 0f, pivot = Offset(cx, cy)) {
                for (i in 0 until dotCount) {
                    val angle = (i.toFloat() / dotCount) * 2f * PI.toFloat()
                    val px = cx + cos(angle) * haloRadius
                    val py = cy + sin(angle) * haloRadius
                    drawCircle(
                        color = accentColor.copy(alpha = if (i % 2 == 0) 0.55f else 0.25f),
                        radius = minDim * 0.022f,
                        center = Offset(px, py),
                    )
                }
            }
        }

        // Soft outer glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.28f),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = minDim * 0.52f,
            ),
            radius = minDim * 0.52f,
            center = Offset(cx, cy),
        )

        // Film-frame rounded body (warm ivory polaroid frame)
        val bodyW = minDim * if (showHalo) 0.56f else 0.78f
        val bodyH = bodyW * 1.06f
        val left = cx - bodyW / 2f
        val top = cy - bodyH / 2f
        val corner = bodyW * 0.24f

        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    OnboardingPalette.WarmIvory,
                    Color(0xFFE7D8C0),
                ),
                startY = top,
                endY = top + bodyH,
            ),
            topLeft = Offset(left, top),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(corner, corner),
        )

        // Inner dark lens window
        val winPad = bodyW * 0.13f
        val winW = bodyW - winPad * 2f
        val winH = bodyH * 0.64f
        val winLeft = left + winPad
        val winTop = top + winPad
        drawRoundRect(
            color = Color(0xFF151418),
            topLeft = Offset(winLeft, winTop),
            size = Size(winW, winH),
            cornerRadius = CornerRadius(corner * 0.55f, corner * 0.55f),
        )

        // Tiny shutter glint on top right of frame
        drawCircle(
            color = accentColor,
            radius = bodyW * 0.055f,
            center = Offset(left + bodyW - winPad * 0.65f, top + winPad * 0.65f),
        )

        // Expressive eyes inside the dark frame
        val eyeY = winTop + winH * 0.48f
        val eyeOffsetX = winW * 0.22f
        val eyeR = winW * 0.12f

        when (mood) {
            AvatarMood.Joyful -> {
                // Happy upward arcs
                val stroke = Stroke(width = winW * 0.075f, cap = StrokeCap.Round)
                for (sign in listOf(-1f, 1f)) {
                    val ex = cx + sign * eyeOffsetX
                    val arcPath = Path().apply {
                        moveTo(ex - eyeR, eyeY + eyeR * 0.2f)
                        quadraticTo(ex, eyeY - eyeR * 1.05f, ex + eyeR, eyeY + eyeR * 0.2f)
                    }
                    drawPath(arcPath, color = OnboardingPalette.WarmGold, style = stroke)
                }
            }
            AvatarMood.Worried -> {
                // Wide worried eyes with crimson glint
                for (sign in listOf(-1f, 1f)) {
                    val ex = cx + sign * eyeOffsetX
                    drawCircle(Color.White, radius = eyeR * 1.15f, center = Offset(ex, eyeY))
                    drawCircle(Color(0xFF151418), radius = eyeR * 0.58f, center = Offset(ex, eyeY + eyeR * 0.18f))
                    drawCircle(OnboardingPalette.DangerRed, radius = eyeR * 0.22f, center = Offset(ex - eyeR * 0.22f, eyeY - eyeR * 0.18f))
                }
            }
            AvatarMood.Calm, AvatarMood.Curious -> {
                val pupilOffset = if (mood == AvatarMood.Curious) eyeR * 0.22f else 0f
                for (sign in listOf(-1f, 1f)) {
                    val ex = cx + sign * eyeOffsetX
                    drawCircle(Color.White, radius = eyeR * 1.08f, center = Offset(ex, eyeY))
                    drawCircle(Color(0xFF151418), radius = eyeR * 0.62f, center = Offset(ex + pupilOffset, eyeY))
                    drawCircle(Color.White, radius = eyeR * 0.24f, center = Offset(ex - eyeR * 0.2f + pupilOffset, eyeY - eyeR * 0.25f))
                }
            }
        }

        // Bottom polaroid strip subtle line / mouth
        val chinY = winTop + winH + (bodyH - winH - winPad) * 0.48f
        val mouthStroke = Stroke(width = bodyW * 0.05f, cap = StrokeCap.Round)
        val mouthPath = Path().apply {
            val mw = bodyW * 0.14f
            when (mood) {
                AvatarMood.Worried -> {
                    moveTo(cx - mw, chinY + mw * 0.25f)
                    quadraticTo(cx, chinY - mw * 0.35f, cx + mw, chinY + mw * 0.25f)
                }
                AvatarMood.Joyful -> {
                    moveTo(cx - mw * 1.2f, chinY - mw * 0.15f)
                    quadraticTo(cx, chinY + mw * 0.7f, cx + mw * 1.2f, chinY - mw * 0.15f)
                }
                else -> {
                    moveTo(cx - mw, chinY)
                    quadraticTo(cx, chinY + mw * 0.45f, cx + mw, chinY)
                }
            }
        }
        drawPath(mouthPath, color = Color(0xFF3A343B), style = mouthStroke)
    }
}

@Composable
internal fun ConversationalQuestionHeader(
    question: String,
    mood: AvatarMood = AvatarMood.Curious,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DayFramesApertureAvatar(
            mood = mood,
            size = 48.dp,
            showHalo = true,
            modifier = Modifier.padding(top = 2.dp),
        )
        Surface(
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp),
            color = OnboardingPalette.BubbleSurface,
            border = BorderStroke(1.dp, OnboardingPalette.BubbleBorder),
            modifier = Modifier.weight(1f),
        ) {
            TypewriterText(
                text = question,
                fontSize = 18.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.SemiBold,
                charDelayMs = 16L,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
    }
}

private data class SampleFrameCard(
    val title: String,
    val date: String,
    val skyTop: Color,
    val skyBottom: Color,
    val accent: Color,
    val sceneKind: Int,
)

@Composable
internal fun WelcomePhoneShowcase(
    sampleTitles: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
) {
    val animated = motionEnabled()
    val cards = remember(sampleTitles) {
        val palette = listOf(
            Triple(Color(0xFF2B1E1A), Color(0xFF6B3E2E), Color(0xFFF5C478)),
            Triple(Color(0xFF172621), Color(0xFF2E5443), Color(0xFF8BE0B0)),
            Triple(Color(0xFF2B1726), Color(0xFF7B3345), Color(0xFFFF6D75)),
            Triple(Color(0xFF16202E), Color(0xFF2C4461), Color(0xFF9AC5F4)),
        )
        sampleTitles.mapIndexed { idx, (title, date) ->
            val p = palette[idx % palette.size]
            SampleFrameCard(
                title = title,
                date = date,
                skyTop = p.first,
                skyBottom = p.second,
                accent = p.third,
                sceneKind = idx % 4,
            )
        }
    }

    var activeIndex by remember { mutableIntStateOf(0) }
    var frameCounter by remember { mutableIntStateOf(1) }

    LaunchedEffect(animated) {
        if (!animated) {
            frameCounter = 365
            return@LaunchedEffect
        }
        while (true) {
            delay(1650L)
            activeIndex = (activeIndex + 1) % cards.size.coerceAtLeast(1)
            frameCounter = if (frameCounter >= 365) 1 else (frameCounter + 37).coerceAtMost(365)
        }
    }

    val slideProgress = remember { Animatable(0f) }
    LaunchedEffect(activeIndex, animated) {
        if (!animated) {
            slideProgress.snapTo(1f)
        } else {
            slideProgress.snapTo(0f)
            slideProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
    }

    Box(
        modifier = modifier
            .width(236.dp)
            .height(318.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Dotted glowing phone border
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(
                width = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 6.dp.toPx()), 0f),
                cap = StrokeCap.Round,
            )
            drawRoundRect(
                color = OnboardingPalette.WarmGold.copy(alpha = 0.55f),
                topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
                cornerRadius = CornerRadius(32.dp.toPx(), 32.dp.toPx()),
                style = stroke,
            )
        }

        // Inner phone container
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF0B0B0E))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(26.dp))
                .padding(12.dp),
        ) {
            val currentCard = cards.getOrNull(activeIndex)
            if (currentCard != null) {
                val t = slideProgress.value
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 0.25f + 0.75f * t
                            translationY = (1f - t) * 26.dp.toPx()
                            scaleX = 0.96f + 0.04f * t
                            scaleY = 0.96f + 0.04f * t
                        },
                ) {
                    // Procedural illustrated photo frame
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp)),
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(currentCard.skyTop, currentCard.skyBottom),
                                ),
                            )
                            val w = size.width
                            val h = size.height
                            when (currentCard.sceneKind) {
                                0 -> {
                                    // Warm morning chai cup + rising steam
                                    drawCircle(
                                        color = currentCard.accent.copy(alpha = 0.22f),
                                        radius = w * 0.42f,
                                        center = Offset(w * 0.5f, h * 0.55f),
                                    )
                                    drawRoundRect(
                                        color = OnboardingPalette.WarmIvory,
                                        topLeft = Offset(w * 0.32f, h * 0.56f),
                                        size = Size(w * 0.36f, h * 0.26f),
                                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                    )
                                    val steamStroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                                    for (sx in listOf(0.42f, 0.5f, 0.58f)) {
                                        val p = Path().apply {
                                            moveTo(w * sx, h * 0.50f)
                                            quadraticTo(w * (sx - 0.04f), h * 0.41f, w * sx, h * 0.32f)
                                        }
                                        drawPath(p, color = OnboardingPalette.WarmIvory.copy(alpha = 0.65f), style = steamStroke)
                                    }
                                }
                                1 -> {
                                    // Quiet walk path + glowing moon
                                    drawCircle(
                                        color = currentCard.accent.copy(alpha = 0.85f),
                                        radius = w * 0.11f,
                                        center = Offset(w * 0.72f, h * 0.26f),
                                    )
                                    val hill = Path().apply {
                                        moveTo(0f, h * 0.68f)
                                        quadraticTo(w * 0.35f, h * 0.55f, w, h * 0.64f)
                                        lineTo(w, h)
                                        lineTo(0f, h)
                                        close()
                                    }
                                    drawPath(hill, color = Color(0xFF14241D))
                                    val trail = Path().apply {
                                        moveTo(w * 0.45f, h * 0.62f)
                                        lineTo(w * 0.52f, h * 0.62f)
                                        lineTo(w * 0.68f, h)
                                        lineTo(w * 0.28f, h)
                                        close()
                                    }
                                    drawPath(trail, color = currentCard.accent.copy(alpha = 0.35f))
                                }
                                2 -> {
                                    // Late sunset sun over dark hills
                                    drawCircle(
                                        color = currentCard.accent.copy(alpha = 0.9f),
                                        radius = w * 0.19f,
                                        center = Offset(w * 0.5f, h * 0.52f),
                                    )
                                    val hill = Path().apply {
                                        moveTo(0f, h * 0.62f)
                                        quadraticTo(w * 0.28f, h * 0.52f, w * 0.6f, h * 0.62f)
                                        quadraticTo(w * 0.85f, h * 0.69f, w, h * 0.58f)
                                        lineTo(w, h)
                                        lineTo(0f, h)
                                        close()
                                    }
                                    drawPath(hill, color = Color(0xFF140C14))
                                }
                                else -> {
                                    // Rain on glass bokeh lights
                                    val lights = listOf(
                                        Triple(0.28f, 0.34f, 0.14f),
                                        Triple(0.68f, 0.42f, 0.18f),
                                        Triple(0.45f, 0.66f, 0.12f),
                                        Triple(0.76f, 0.72f, 0.09f),
                                    )
                                    for ((lx, ly, lr) in lights) {
                                        drawCircle(
                                            color = currentCard.accent.copy(alpha = 0.35f),
                                            radius = w * lr,
                                            center = Offset(w * lx, h * ly),
                                        )
                                    }
                                    val rainStroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                                    for (rx in listOf(0.22f, 0.38f, 0.54f, 0.72f, 0.84f)) {
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.28f),
                                            start = Offset(w * rx, h * 0.16f),
                                            end = Offset(w * (rx - 0.05f), h * 0.36f),
                                            strokeWidth = rainStroke.width,
                                            cap = StrokeCap.Round,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = currentCard.title,
                            color = OnboardingPalette.WarmIvory,
                            fontFamily = DayFramesTheme.memoryCaption.fontFamily,
                            fontSize = 18.sp,
                        )
                        Text(
                            text = currentCard.date,
                            color = Color.White.copy(alpha = 0.55f),
                            fontFamily = InterFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            // Floating counter badge like BrainPal's top pill
            Surface(
                shape = CircleShape,
                color = Color(0xCC181512),
                border = BorderStroke(1.dp, OnboardingPalette.WarmGold.copy(alpha = 0.35f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DayFramesApertureAvatar(
                        mood = AvatarMood.Joyful,
                        size = 18.dp,
                    )
                    Text(
                        text = "Frame $frameCounter",
                        color = OnboardingPalette.WarmIvory,
                        fontFamily = InterFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

private data class OrbitParticle(
    val startX: Float,
    val startY: Float,
    val ringIndex: Int,
    val angle: Float,
    val radiusScale: Float,
    val sizeDp: Float,
)

@Composable
internal fun IntroParticleAssemblyCanvas(
    mood: AvatarMood,
    tightRing: Boolean,
    modifier: Modifier = Modifier,
) {
    val animated = motionEnabled()
    val assembly = remember { Animatable(if (animated) 0f else 1f) }
    LaunchedEffect(animated) {
        if (!animated) {
            assembly.snapTo(1f)
        } else {
            assembly.animateTo(1f, tween(1350, easing = FastOutSlowInEasing))
        }
    }

    val ringTightness by animateFloatAsState(
        targetValue = if (tightRing) 0.84f else 1f,
        animationSpec = if (animated) tween(700, easing = FastOutSlowInEasing) else snap(),
        label = "IntroRingTight",
    )

    val transition = rememberInfiniteTransition(label = "IntroOrbit")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "IntroOrbitAngle",
    )

    val dots = remember {
        List(180) { i ->
            val seed = (i * 1103515245 + 12345)
            fun u(shift: Int) = (((seed ushr shift) and 0xFF) / 255f)
            val ring = i % 3
            val angle = (i.toFloat() / 60f) * 2f * PI.toFloat() + ring * 0.35f
            OrbitParticle(
                startX = (u(0) - 0.5f) * 2.2f,
                startY = (u(8) - 0.5f) * 2.2f,
                ringIndex = ring,
                angle = angle,
                radiusScale = 0.62f + ring * 0.16f + (u(16) - 0.5f) * 0.04f,
                sizeDp = 1.6f + (ring % 2) * 0.6f,
            )
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = min(size.width, size.height) * 0.46f * ringTightness
            val t = assembly.value
            val rot = if (animated) orbitAngle else 0f

            for (d in dots) {
                val targetAngle = d.angle + rot * (if (d.ringIndex % 2 == 0) 1f else -0.6f)
                val targetX = cx + cos(targetAngle) * maxR * d.radiusScale
                val targetY = cy + sin(targetAngle) * maxR * d.radiusScale
                val sx = cx + d.startX * size.width * 0.55f
                val sy = cy + d.startY * size.height * 0.55f
                val px = sx + (targetX - sx) * t
                val py = sy + (targetY - sy) * t
                val alpha = (0.25f + 0.65f * t) * (1f - d.ringIndex * 0.16f)
                drawCircle(
                    color = OnboardingPalette.WarmGold.copy(alpha = alpha),
                    radius = d.sizeDp.dp.toPx(),
                    center = Offset(px, py),
                )
            }
        }
        DayFramesApertureAvatar(
            mood = mood,
            size = 94.dp,
            modifier = Modifier.graphicsLayer {
                val s = 0.6f + 0.4f * assembly.value
                scaleX = s
                scaleY = s
                alpha = assembly.value
            },
        )
    }
}

@Composable
internal fun EscalatingDaysCanvas(
    phaseProgress: Float,
    modifier: Modifier = Modifier,
) {
    val animated = motionEnabled()
    val transition = rememberInfiniteTransition(label = "ScareRingSpin")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ScareSpin",
    )

    val dots = remember {
        List(320) { i ->
            val goldenAngle = 2.3999632f
            val rFrac = sqrt((i + 1f) / 320f)
            val theta = i * goldenAngle
            Triple(rFrac, theta, (i % 5) * 0.25f)
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = min(size.width, size.height) * 0.47f
        val innerVoid = maxR * 0.42f
        val visibleFraction = (0.18f + 0.82f * phaseProgress).coerceIn(0f, 1f)
        val activeCount = (dots.size * visibleFraction).toInt()
        val rot = if (animated) spin else 0f

        for (i in 0 until activeCount) {
            val (rFrac, theta, flickerSeed) = dots[i]
            val r = innerVoid + (maxR - innerVoid) * rFrac * (0.55f + 0.45f * phaseProgress)
            val ang = theta + rot * (0.5f + 0.4f * (1f - rFrac))
            val px = cx + cos(ang) * r
            val py = cy + sin(ang) * r

            val dangerRatio = ((phaseProgress - 0.22f) / 0.78f).coerceIn(0f, 1f)
            val color = when {
                i % 7 == 0 && dangerRatio > 0.3f -> OnboardingPalette.DangerRed
                dangerRatio > 0.55f -> lerp(OnboardingPalette.WarmGold, OnboardingPalette.DangerRed, (dangerRatio - 0.55f) / 0.45f)
                else -> lerp(OnboardingPalette.WarmIvory, OnboardingPalette.WarmGold, dangerRatio)
            }
            val alpha = 0.35f + 0.55f * (0.5f + 0.5f * sin(rot * 2f + flickerSeed * 6f))
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = (1.6f + rFrac * 1.4f).dp.toPx(),
                center = Offset(px, py),
            )
        }
    }
}

@Composable
internal fun YearDotMatrixCanvas(
    isJoy: Boolean,
    modifier: Modifier = Modifier,
) {
    val animated = motionEnabled()
    val sweep = remember(isJoy) { Animatable(if (animated) 0f else 1f) }
    LaunchedEffect(isJoy, animated) {
        if (!animated) {
            sweep.snapTo(1f)
        } else {
            sweep.snapTo(0f)
            sweep.animateTo(1f, tween(durationMillis = 1500, easing = FastOutSlowInEasing))
        }
    }

    // 12 mini-months (4 columns x 3 rows), each with 6x5 = 30 day dots (360 days)
    val keptIndices = remember { setOf(14, 73, 148, 226, 319) }

    Canvas(modifier = modifier) {
        val colsMonth = 4
        val rowsMonth = 3
        val monthGapX = 14.dp.toPx()
        val monthGapY = 14.dp.toPx()
        val availW = size.width - monthGapX * (colsMonth - 1)
        val availH = size.height - monthGapY * (rowsMonth - 1)
        val monthW = availW / colsMonth
        val monthH = availH / rowsMonth

        val dotsX = 6
        val dotsY = 5
        val cellW = monthW / dotsX
        val cellH = monthH / dotsY
        val dotR = min(cellW, cellH) * 0.28f
        val p = sweep.value

        var globalIndex = 0
        for (mr in 0 until rowsMonth) {
            for (mc in 0 until colsMonth) {
                val mx = mc * (monthW + monthGapX)
                val my = mr * (monthH + monthGapY)
                // Tiny 3-dot month header bar like BrainPal calendar
                for (hDot in 0 until 3) {
                    drawCircle(
                        color = if (isJoy) OnboardingPalette.WarmGold.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                        radius = dotR * 0.55f,
                        center = Offset(mx + cellW * (0.4f + hDot * 0.55f), my - 5.dp.toPx()),
                    )
                }

                for (dr in 0 until dotsY) {
                    for (dc in 0 until dotsX) {
                        val idx = globalIndex++
                        val normalized = idx / 360f
                        val cx = mx + (dc + 0.5f) * cellW
                        val cy = my + (dr + 0.5f) * cellH

                        val color: Color
                        val radius: Float
                        if (isJoy) {
                            val lit = p >= normalized
                            color = when {
                                !lit -> OnboardingPalette.AshDot
                                idx % 11 == 0 -> OnboardingPalette.LivingMint
                                else -> OnboardingPalette.WarmGold
                            }
                            radius = if (lit) dotR * 1.08f else dotR * 0.88f
                        } else {
                            // Scare: dots extinguish behind the sweep, leaving only 5 faint memories
                            val swept = p >= normalized
                            val kept = idx in keptIndices
                            color = when {
                                !swept -> OnboardingPalette.WarmIvory.copy(alpha = 0.35f)
                                kept -> OnboardingPalette.DangerRed
                                else -> OnboardingPalette.AshDot.copy(alpha = 0.72f)
                            }
                            radius = if (swept && kept) dotR * 1.28f else dotR * 0.9f
                        }

                        drawCircle(
                            color = color,
                            radius = radius,
                            center = Offset(cx, cy),
                        )
                    }
                }
            }
        }
    }
}

private data class HeadPoint(
    val nx: Float,
    val ny: Float,
    val isCrown: Boolean,
    val driftSeed: Float,
)

@Composable
internal fun MemorySilhouetteCanvas(
    isJoy: Boolean,
    modifier: Modifier = Modifier,
) {
    val animated = motionEnabled()
    val transition = rememberInfiniteTransition(label = "HeadDrift")
    val driftClock by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "HeadDriftClock",
    )

    val starPulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "MindStarPulse",
    )

    val points = remember {
        // Generate crisp dotted human side-profile head + neck inside normalized [0..1, 0..1]
        val list = mutableListOf<HeadPoint>()
        val cols = 28
        val rows = 32
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val x = c / (cols - 1f)
                val y = r / (rows - 1f)
                // Cranium ellipse centered at (0.46, 0.40)
                val dx = (x - 0.46f) / 0.31f
                val dy = (y - 0.40f) / 0.32f
                val inCranium = dx * dx + dy * dy <= 1f
                // Nose/face protrusion facing right around x=[0.66..0.82], y=[0.38..0.64]
                val inJaw = x in 0.36f..0.72f && y in 0.45f..0.71f
                val inNose = x in 0.70f..0.79f && y in 0.44f..0.55f && (y - 0.44f) >= (x - 0.70f) * 0.8f
                // Neck
                val inNeck = x in 0.34f..0.56f && y in 0.70f..0.92f

                if (inCranium || inJaw || inNose || inNeck) {
                    val isCrown = y < 0.34f && x > 0.30f && x < 0.72f
                    val seed = (((r * 31 + c * 17) * 2654435761L).toInt() and 0xFF) / 255f
                    list += HeadPoint(x, y, isCrown = isCrown, driftSeed = seed)
                }
            }
        }
        list
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val dim = min(w, h)
        val ox = (w - dim) / 2f
        val oy = (h - dim) / 2f
        val t = if (animated) driftClock else 0.5f

        for (pt in points) {
            var px = ox + pt.nx * dim
            var py = oy + pt.ny * dim
            var alpha = 0.72f
            var dotColor = OnboardingPalette.WarmGold

            if (!isJoy && pt.isCrown) {
                // Fracture & drift upward like evaporating memories
                val phase = (t + pt.driftSeed) % 1f
                py -= phase * dim * 0.22f
                px += sin(phase * PI.toFloat() * 2f + pt.driftSeed * 6f) * dim * 0.03f
                alpha = (1f - phase) * 0.85f
                dotColor = if (pt.driftSeed > 0.4f) OnboardingPalette.DangerRed else OnboardingPalette.WarmIvory
            } else if (!isJoy) {
                alpha = 0.25f + 0.45f * pt.ny
                dotColor = OnboardingPalette.WarmIvory.copy(alpha = 0.8f)
            } else {
                alpha = 0.6f + 0.3f * (1f - pt.ny)
            }

            drawCircle(
                color = dotColor.copy(alpha = alpha),
                radius = 1.9.dp.toPx(),
                center = Offset(px, py),
            )
        }

        // Mind emblem in center of forehead/brain
        val mindCenter = Offset(ox + dim * 0.47f, oy + dim * 0.38f)
        if (isJoy) {
            val glowR = dim * 0.16f * (if (animated) starPulse else 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        OnboardingPalette.WarmGold.copy(alpha = 0.55f),
                        Color.Transparent,
                    ),
                    center = mindCenter,
                    radius = glowR,
                ),
                radius = glowR,
                center = mindCenter,
            )
            // Crisp 4-point warm star inside mind
            val starR = dim * 0.085f * (if (animated) starPulse else 1f)
            val starPath = Path().apply {
                moveTo(mindCenter.x, mindCenter.y - starR)
                quadraticTo(mindCenter.x, mindCenter.y, mindCenter.x + starR, mindCenter.y)
                quadraticTo(mindCenter.x, mindCenter.y, mindCenter.x, mindCenter.y + starR)
                quadraticTo(mindCenter.x, mindCenter.y, mindCenter.x - starR, mindCenter.y)
                quadraticTo(mindCenter.x, mindCenter.y, mindCenter.x, mindCenter.y - starR)
                close()
            }
            drawPath(starPath, color = OnboardingPalette.WarmIvory)
        } else {
            // Faint hollow broken circle inside mind
            drawCircle(
                color = OnboardingPalette.DangerRed.copy(alpha = 0.65f),
                radius = dim * 0.065f,
                center = mindCenter,
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()), 0f),
                ),
            )
        }
    }
}

@Composable
internal fun ProtectiveFrameShieldCanvas(
    modifier: Modifier = Modifier,
) {
    val animated = motionEnabled()
    val snapProgress = remember { Animatable(if (animated) 0f else 1f) }
    LaunchedEffect(animated) {
        if (!animated) {
            snapProgress.snapTo(1f)
        } else {
            snapProgress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
    }

    val transition = rememberInfiniteTransition(label = "ShieldPulse")
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ShieldScalePulse",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = snapProgress.value
            val cx = size.width / 2f
            val cy = size.height / 2f
            val dim = min(size.width, size.height)
            val s = if (animated) pulse else 1f

            // Shattering red fragments dispersing outward
            if (t < 0.98f) {
                val fragCount = 12
                for (i in 0 until fragCount) {
                    val ang = (i.toFloat() / fragCount) * 2f * PI.toFloat()
                    val dist = dim * (0.18f + 0.38f * t)
                    val fx = cx + cos(ang) * dist
                    val fy = cy + sin(ang) * dist
                    drawRect(
                        color = OnboardingPalette.DangerRed.copy(alpha = (1f - t) * 0.75f),
                        topLeft = Offset(fx - 4.dp.toPx(), fy - 4.dp.toPx()),
                        size = Size(8.dp.toPx(), 8.dp.toPx()),
                    )
                }
            }

            // Double protective dotted rounded frame shield
            for (layer in 0..1) {
                val boxSize = dim * (0.58f + layer * 0.11f) * s * (0.75f + 0.25f * t)
                val left = cx - boxSize / 2f
                val top = cy - boxSize / 2f
                val corner = boxSize * 0.26f
                drawRoundRect(
                    color = OnboardingPalette.WarmGold.copy(alpha = (0.85f - layer * 0.35f) * t),
                    topLeft = Offset(left, top),
                    size = Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(
                        width = (2.4f - layer * 0.6f).dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 6.dp.toPx()), 0f),
                        cap = StrokeCap.Round,
                    ),
                )
            }
        }

        DayFramesApertureAvatar(
            mood = AvatarMood.Joyful,
            size = 96.dp,
            modifier = Modifier.graphicsLayer {
                val s = 0.7f + 0.3f * snapProgress.value
                scaleX = s
                scaleY = s
            },
        )
    }
}

@Composable
internal fun OnboardingGlowButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCrimson: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val animated = motionEnabled()

    val topColor = when {
        !enabled -> Color(0xFF202026)
        isCrimson -> Color(0xFFFF626B)
        else -> OnboardingPalette.WarmButtonTop
    }
    val bottomColor = when {
        !enabled -> Color(0xFF1A1A20)
        isCrimson -> OnboardingPalette.DangerRed
        else -> OnboardingPalette.WarmButtonBottom
    }
    val contentColor = when {
        !enabled -> Color.White.copy(alpha = 0.36f)
        isCrimson -> Color.White
        else -> Color(0xFF1A140C)
    }

    val containerAlpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.75f,
        animationSpec = if (animated) tween(200) else snap(),
        label = "GlowBtnAlpha",
    )

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = interaction,
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = contentColor,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .graphicsLayer { alpha = containerAlpha }
            .pressScale(interaction, pressedScale = 0.97f, enabled = enabled),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                .padding(horizontal = 20.dp, vertical = 15.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = contentColor,
                        strokeWidth = 2.dp,
                    )
                }
                Text(
                    text = label,
                    color = contentColor,
                    fontFamily = InterFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
internal fun OnboardingOptionCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val animated = motionEnabled()
    val interaction = remember { MutableInteractionSource() }

    val bgColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF282014) else Color(0xFF101014),
        animationSpec = if (animated) tween(180) else snap(),
        label = "OptionBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) OnboardingPalette.WarmGold else Color(0xFF23232A),
        animationSpec = if (animated) tween(180) else snap(),
        label = "OptionBorder",
    )
    val checkScale by animateDpAsState(
        targetValue = if (selected) 22.dp else 20.dp,
        animationSpec = if (animated) tween(180) else snap(),
        label = "OptionCheck",
    )

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interaction,
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .pressScale(interaction, pressedScale = 0.98f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                color = if (selected) OnboardingPalette.WarmIvory else Color.White.copy(alpha = 0.90f),
                fontFamily = InterFont,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(checkScale)
                    .clip(CircleShape)
                    .background(if (selected) OnboardingPalette.WarmGold else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (selected) OnboardingPalette.WarmGold else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Canvas(modifier = Modifier.size(10.dp)) {
                        val path = Path().apply {
                            moveTo(size.width * 0.16f, size.height * 0.52f)
                            lineTo(size.width * 0.42f, size.height * 0.78f)
                            lineTo(size.width * 0.86f, size.height * 0.24f)
                        }
                        drawPath(
                            path,
                            color = Color(0xFF1A140C),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
            }
        }
    }
}
