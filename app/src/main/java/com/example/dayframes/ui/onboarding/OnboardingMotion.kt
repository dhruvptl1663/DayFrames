package com.example.dayframes.ui.onboarding

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dayframes.ui.theme.DayFramesTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.floor

/** The one set of curves and durations every onboarding screen moves with. */
internal object OnboardingMotion {
    /** Long, soft landing. Used for anything arriving. */
    val Arrive = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    /** Leaves promptly. Used for anything departing. */
    val Depart = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    const val ArriveMillis = 620
    const val DepartMillis = 160
    const val FirstDelayMillis = 150
    const val StaggerMillis = 45

    fun <T> state(millis: Int = 320): FiniteAnimationSpec<T> = tween(millis, easing = Arrive)

    /** Critically damped travel for things that change place. */
    fun <T> glide(): FiniteAnimationSpec<T> = spring(Spring.DampingRatioNoBouncy, 190f)
}

/** What the content of a page needs to know to animate with that page's transition. */
@OptIn(ExperimentalSharedTransitionApi::class)
internal class PageMotion(
    val visibility: AnimatedVisibilityScope,
    /** 1 when moving forward through the flow, -1 when moving back. */
    val direction: Int,
    val shared: SharedTransitionScope? = null,
)

internal val LocalPageMotion = compositionLocalOf<PageMotion?> { null }

/** Signed distance from rest: 0 when settled, towards ±1 while arriving or leaving. */
@Composable
internal fun pageOffset(
    order: Int = 0,
    arriveMillis: Int = OnboardingMotion.ArriveMillis,
    departMillis: Int = OnboardingMotion.DepartMillis,
): State<Float> {
    val motion = LocalPageMotion.current ?: return remember { mutableFloatStateOf(0f) }
    return motion.visibility.transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.Visible) {
                tween(
                    arriveMillis,
                    OnboardingMotion.FirstDelayMillis + order * OnboardingMotion.StaggerMillis,
                    OnboardingMotion.Arrive,
                )
            } else {
                tween(departMillis, easing = OnboardingMotion.Depart)
            }
        },
        label = "PageOffset",
    ) { state ->
        when (state) {
            EnterExitState.PreEnter -> motion.direction.toFloat()
            EnterExitState.Visible -> 0f
            EnterExitState.PostExit -> -motion.direction.toFloat()
        }
    }
}

/**
 * Brings an element in with its page: a short rise, a fade, and optionally a focus pull. [order]
 * staggers elements; they all leave together. Runs in the draw phase, so it never relayouts.
 */
@Composable
internal fun Modifier.reveal(
    order: Int = 0,
    distance: Dp = 24.dp,
    fromScale: Float = 1f,
    blur: Dp = 0.dp,
    unclipped: Boolean = false,
): Modifier {
    val offset = pageOffset(order)
    return graphicsLayer {
        val hidden = abs(offset.value).coerceIn(0f, 1f)
        alpha = 1f - hidden
        translationY = offset.value * distance.toPx()
        scaleX = 1f - (1f - fromScale) * hidden
        scaleY = scaleX
        val radius = blur.toPx() * hidden
        renderEffect = if (radius > 0.5f) BlurEffect(radius, radius, TileMode.Decal) else null
        // Offscreen alpha crops whatever draws past the bounds, such as tilted prints.
        if (unclipped) compositingStrategy = CompositingStrategy.ModulateAlpha
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
private val PhotoTravel = BoundsTransform { _, _ -> OnboardingMotion.glide() }

/** Carries a photo from its place on one page to its place on the next. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.travelsBetweenPages(key: Any): Modifier {
    val motion = LocalPageMotion.current ?: return this
    val shared = motion.shared ?: return this
    return with(shared) {
        this@travelsBetweenPages.sharedElement(
            rememberSharedContentState(key),
            motion.visibility,
            boundsTransform = PhotoTravel,
        )
    }
}

/** Quick to give under the finger, unhurried on release. */
@Composable
internal fun Modifier.softPress(source: InteractionSource, pressedScale: Float = 0.97f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (pressed) spring(1f, 900f) else spring(0.8f, 320f),
        label = "SoftPress",
    )
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** The single action button of the flow. It stays put while its label and colour change. */
@Composable
internal fun OnboardingCta(
    @StringRes label: Int?,
    forward: Boolean,
    amber: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    var lastLabel by remember { mutableStateOf(label) }
    if (label != null && lastLabel != label) lastLabel = label
    val shown = animateFloatAsState(
        targetValue = if (label != null) 1f else 0f,
        animationSpec = if (label != null) {
            tween(OnboardingMotion.ArriveMillis, 180, OnboardingMotion.Arrive)
        } else {
            tween(OnboardingMotion.DepartMillis, easing = OnboardingMotion.Depart)
        },
        label = "CtaShown",
    )
    val onScreen by remember { derivedStateOf { shown.value > 0f } }
    // Gone entirely when hidden, so it cannot cover the content below it.
    if (label == null && !onScreen) return

    val strength = if (enabled) 1f else 0.5f
    val container = animateColorAsState(
        (if (amber) colors.accentAmber else colors.bgInverse).copy(alpha = strength),
        OnboardingMotion.state(420),
        label = "CtaContainer",
    )
    val content by animateColorAsState(
        colors.textOnLight.copy(alpha = strength),
        OnboardingMotion.state(420),
        label = "CtaContent",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer {
                alpha = shown.value
                translationY = 24.dp.toPx() * (1f - shown.value)
            }
            .softPress(interaction)
            .clip(CircleShape)
            .drawBehind { drawRect(container.value) }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled && label != null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = lastLabel,
            transitionSpec = { rollTransition(forward).using(null) },
            contentAlignment = Alignment.Center,
            label = "CtaLabel",
        ) { shownLabel ->
            if (shownLabel != null) {
                Text(
                    text = stringResource(shownLabel),
                    style = DayFramesTheme.typography.headline,
                    color = content,
                    maxLines = 1,
                )
            }
        }
    }
}

internal fun rollTransition(forward: Boolean) = run {
    val direction = if (forward) 1 else -1
    (fadeIn(tween(420, 120, OnboardingMotion.Arrive)) +
        slideInVertically(tween(520, 110, OnboardingMotion.Arrive)) { direction * it * 2 / 3 }) togetherWith
        (fadeOut(tween(110, easing = OnboardingMotion.Depart)) +
            slideOutVertically(tween(170, easing = OnboardingMotion.Depart)) { -direction * it / 2 })
}

private class Reel(val faces: List<TextLayoutResult>, val digit: Int, val width: Int)

/** A number whose digits roll into place one column after another. */
@Composable
internal fun RollingNumber(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    delayMillis: Int = 200,
    durationMillis: Int = 1300,
    onSettled: () -> Unit = {},
) {
    val measurer = rememberTextMeasurer(cacheSize = 16)
    val density = LocalDensity.current
    val settled by rememberUpdatedState(onSettled)
    val reels = remember(text, style, measurer, density) {
        text.map { char ->
            val digit = Character.digit(char, 10)
            // Keeps to the locale's own numerals.
            val faces = if (digit < 0) {
                listOf(measurer.measure(char.toString(), style))
            } else {
                List(10) { measurer.measure((char - digit + it).toString(), style) }
            }
            Reel(faces, digit, faces[digit.coerceAtLeast(0)].size.width)
        }
    }
    val progress = remember(text) { Animatable(0f) }
    LaunchedEffect(progress) {
        progress.animateTo(1f, tween(durationMillis, delayMillis, LinearEasing))
        settled()
    }
    val height = reels.maxOfOrNull { it.faces.first().size.height } ?: 0
    val size = with(density) { reels.sumOf { it.width }.toDp() to height.toDp() }
    Spacer(
        modifier
            .size(size.first, size.second)
            .drawBehind {
                val stagger = 0.06f
                val span = 1f - stagger * (reels.size - 1).coerceAtMost(8)
                var left = 0f
                clipRect {
                    reels.forEachIndexed { index, reel ->
                        val start = stagger * index.coerceAtMost(8)
                        val time = ((progress.value - start) / span).coerceIn(0f, 1f)
                        val alpha = (time * 8f).coerceAtMost(1f)
                        if (reel.digit < 0) {
                            drawText(reel.faces[0], color, Offset(left, 0f), alpha)
                        } else {
                            val travel = reel.digit + if (index == 0) 0 else 10
                            val position = travel * OnboardingMotion.Arrive.transform(time)
                            val whole = floor(position).toInt()
                            val part = position - whole
                            fun face(number: Int, shift: Float) {
                                val layout = reel.faces[number % 10]
                                drawText(
                                    layout,
                                    color,
                                    Offset(left + (reel.width - layout.size.width) / 2f, shift * height * 0.5f),
                                    alpha * (1f - abs(shift)).let { it * it },
                                )
                            }
                            face(whole, -part)
                            if (part > 0f) face(whole + 1, 1f - part)
                        }
                        left += reel.width
                    }
                }
            },
    )
}

/** A check mark that draws itself, stroke first to last. */
@Composable
internal fun DrawnCheck(visible: Boolean, color: Color, modifier: Modifier = Modifier) {
    val progress = animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (visible) OnboardingMotion.state(460) else tween(120),
        label = "DrawnCheck",
    )
    val path = remember { Path() }
    Spacer(
        modifier.drawBehind {
            val amount = progress.value
            if (amount <= 0f) return@drawBehind
            val unit = size.minDimension / 16f
            val elbow = 0.31f
            val down = (amount / elbow).coerceAtMost(1f)
            val up = ((amount - elbow) / (1f - elbow)).coerceAtLeast(0f)
            path.rewind()
            path.moveTo(2.667f * unit, 8f * unit)
            path.lineTo((2.667f + 3.333f * down) * unit, (8f + 3.333f * down) * unit)
            if (up > 0f) path.lineTo((6f + 7.333f * up) * unit, (11.333f - 7.333f * up) * unit)
            drawPath(
                path,
                color,
                alpha = (amount * 4f).coerceAtMost(1f),
                style = Stroke(1.5f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        },
    )
}

/**
 * The flow's large photos, decoded off the main thread ahead of the page that shows them.
 * Decoding them during a page change is what makes it stutter.
 */
internal class OnboardingArt(private val resources: Resources) {
    private val bitmaps = mutableStateMapOf<Int, ImageBitmap>()

    operator fun get(@DrawableRes id: Int): ImageBitmap? = bitmaps[id]

    suspend fun load(@DrawableRes id: Int, sampleSize: Int = 1) {
        if (id in bitmaps) return
        val bitmap = withContext(Dispatchers.IO) {
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeResource(resources, id, options)?.apply { prepareToDraw() }
        }
        if (bitmap != null) bitmaps[id] = bitmap.asImageBitmap()
    }
}

internal val LocalOnboardingArt = compositionLocalOf<OnboardingArt?> { null }
