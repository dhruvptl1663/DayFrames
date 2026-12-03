package com.example.dayframes.ui.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

internal const val OpenMillis = 320
internal const val ReturnMillis = 260
internal const val QuickMotionMillis = 160
internal const val StandardMotionMillis = 240

internal object MotionSpecs {
    val TactileSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMediumLow,
    )
    val SnappySpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )
    val ColorTween: TweenSpec<Color> = tween(
        durationMillis = 180,
        easing = FastOutSlowInEasing,
    )
    val StandardTween: TweenSpec<Float> = tween(
        durationMillis = StandardMotionMillis,
        easing = FastOutSlowInEasing,
    )
}

internal fun LazyListState.photoPosition(id: String): Float {
    val layout = layoutInfo
    val item = layout.visibleItemsInfo.firstOrNull { it.key == id } ?: return 0f
    val span = (layout.viewportEndOffset - layout.viewportStartOffset).coerceAtLeast(1)
    val logicalPosition = ((2f * (item.offset - layout.viewportStartOffset) + item.size) / span - 1f).coerceIn(-1f, 1f)
    return if (layout.reverseLayout) -logicalPosition else logicalPosition
}

@Composable
internal fun motionEnabled(): Boolean {
    val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    return (scale?.scaleFactor ?: 1f) > 0f
}

@Composable
internal fun rememberPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val animated = motionEnabled()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) pressedScale else 1f,
        animationSpec = if (animated) MotionSpecs.TactileSpring else snap(),
        label = "PressScale",
    )
    return scale
}

@Composable
internal fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
): Modifier {
    val scale = rememberPressScale(interactionSource, pressedScale, enabled)
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
internal fun animateMotionColor(
    targetValue: Color,
    label: String = "MotionColor",
): State<Color> {
    val animated = motionEnabled()
    return animateColorAsState(
        targetValue = targetValue,
        animationSpec = if (animated) MotionSpecs.ColorTween else snap(),
        label = label,
    )
}

/**
 * Subtle staggered fade-and-rise reveal for cards, sheet rows, and profile sections.
 */
internal fun Modifier.enterSoftly(
    index: Int = 0,
    delayStepMillis: Int = 35,
    offsetDp: Dp = 10.dp,
): Modifier = composed {
    val animated = motionEnabled()
    val progress = remember { Animatable(if (animated) 0f else 1f) }
    LaunchedEffect(animated) {
        if (!animated) {
            progress.snapTo(1f)
        } else {
            val wait = (index * delayStepMillis).coerceAtMost(240)
            if (wait > 0) delay(wait.toLong())
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = StandardMotionMillis, easing = FastOutSlowInEasing),
            )
        }
    }
    graphicsLayer {
        val t = progress.value
        alpha = t
        translationY = (1f - t) * offsetDp.toPx()
    }
}

// Uniform overscan keeps every edge covered at either end of the parallax range.
internal fun Modifier.photoLayer(position: () -> Float, amount: () -> Float) = graphicsLayer {
    val travel = 8.dp.toPx() * amount()
    scaleX = 1f + 2f * travel / size.height.coerceAtLeast(1f)
    scaleY = scaleX
    translationY = -position() * travel
}

@OptIn(ExperimentalSharedTransitionApi::class)
internal class PhotoTransition(
    private val shared: SharedTransitionScope,
    private val scene: AnimatedVisibilityScope,
    private val opening: Boolean,
    val enabled: Boolean,
) {
    @Composable
    fun bounds(photo: JournalPhoto): Modifier = with(shared) {
        if (!enabled) Modifier else Modifier.sharedElement(
            rememberSharedContentState(photo.id), scene,
            boundsTransform = { _, _ -> tween(if (opening) OpenMillis else ReturnMillis, easing = LinearOutSlowInEasing) },
        )
    }
}
