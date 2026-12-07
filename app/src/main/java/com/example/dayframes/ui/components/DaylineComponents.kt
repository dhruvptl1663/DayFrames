package com.example.dayframes.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dayframes.R
import com.example.dayframes.ui.camera.MemoryMood
import com.example.dayframes.ui.home.MotionSpecs
import com.example.dayframes.ui.home.motionEnabled
import com.example.dayframes.ui.home.pressScale
import com.example.dayframes.ui.theme.DayFramesTheme
import dev.chrisbanes.haze.HazeState

internal enum class DaylinePillStyle {
    Primary,
    Amber,
    Danger,
    Glass,
    Text,
}

@Composable
internal fun DaylinePillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: DaylinePillStyle = DaylinePillStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingLabel: String? = null,
    leadingEmoji: String? = null,
    @DrawableRes leadingIcon: Int? = null,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val interaction = remember { MutableInteractionSource() }

    val height = when (style) {
        DaylinePillStyle.Primary, DaylinePillStyle.Amber, DaylinePillStyle.Danger -> 52.dp
        DaylinePillStyle.Glass, DaylinePillStyle.Text -> 40.dp
    }
    val horizontalPadding = when (style) {
        DaylinePillStyle.Primary, DaylinePillStyle.Amber, DaylinePillStyle.Danger -> 24.dp
        DaylinePillStyle.Glass -> 16.dp
        DaylinePillStyle.Text -> 12.dp
    }
    val containerColor = when (style) {
        DaylinePillStyle.Primary -> colors.bgInverse
        DaylinePillStyle.Amber -> colors.accentAmber
        DaylinePillStyle.Danger -> colors.statusDanger
        DaylinePillStyle.Glass -> colors.bgGlass
        DaylinePillStyle.Text -> Color.Transparent
    }
    val contentColor = when (style) {
        DaylinePillStyle.Primary, DaylinePillStyle.Amber -> colors.textOnLight
        DaylinePillStyle.Danger -> colors.textPrimary
        DaylinePillStyle.Glass -> colors.textPrimary
        DaylinePillStyle.Text -> colors.textSecondary
    }
    val textStyle = when (style) {
        DaylinePillStyle.Primary, DaylinePillStyle.Amber, DaylinePillStyle.Danger -> typography.headline
        DaylinePillStyle.Glass, DaylinePillStyle.Text -> typography.calloutMedium
    }
    val border = if (style == DaylinePillStyle.Glass) {
        BorderStroke(1.dp, colors.strokeHairline)
    } else {
        null
    }

    Surface(
        onClick = onClick,
        enabled = enabled && !loading,
        interactionSource = interaction,
        shape = CircleShape,
        color = if (enabled) containerColor else containerColor.copy(alpha = 0.5f),
        contentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
        border = border,
        modifier = modifier
            .height(height)
            .pressScale(interaction, pressedScale = 0.97f, enabled = enabled && !loading)
            .then(
                if (style == DaylinePillStyle.Glass) {
                    Modifier.topInnerHighlight(colors.glassInnerHighlight, CircleShape)
                } else {
                    Modifier
                },
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = contentColor,
                    strokeWidth = 2.dp,
                )
                if (!loadingLabel.isNullOrEmpty()) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = loadingLabel,
                        style = textStyle,
                        color = contentColor,
                        maxLines = 1,
                    )
                }
            } else {
                if (leadingIcon != null) {
                    Icon(
                        painter = painterResource(leadingIcon),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = contentColor,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                if (!leadingEmoji.isNullOrEmpty()) {
                    Text(
                        text = leadingEmoji,
                        style = textStyle,
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = label,
                    style = textStyle,
                    color = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun DaylineGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(DayFramesTheme.radii.lg),
    style: DaylineGlassStyle = DaylineGlassStyle.Card,
    containerColor: Color = Color.Unspecified,
    borderColor: Color = DayFramesTheme.colors.strokeHairline,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    hazeState: HazeState? = LocalDaylineHazeState.current,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .daylineGlass(
                shape = shape,
                style = style,
                hazeState = hazeState,
                fill = if (containerColor != Color.Unspecified) containerColor else style.fill,
                borderColor = borderColor,
            )
            .padding(contentPadding),
        content = content,
    )
}

@Composable
internal fun DaylineSolidCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(DayFramesTheme.radii.lg),
    containerColor: Color = DayFramesTheme.colors.bgCard,
    borderColor: Color = DayFramesTheme.colors.strokeHairline,
    elevated: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .then(
                if (elevated) {
                    // Figma Elevation/Raised: y 8 / blur 24 / black 55%
                    Modifier.dropShadow(shape, Color.Black.copy(alpha = 0.55f), offsetY = 8.dp, blur = 24.dp)
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
internal fun DaylineIconCircleButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    enabled: Boolean = true,
    tint: Color = DayFramesTheme.colors.textPrimary,
    style: DaylineGlassStyle = DaylineGlassStyle.Card,
    hazeState: HazeState? = LocalDaylineHazeState.current,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val resolvedTint = if (enabled) tint else tint.copy(alpha = 0.4f)
    Box(
        modifier = modifier
            .size(size)
            .pressScale(interaction, pressedScale = 0.90f, enabled = enabled)
            .daylineGlass(CircleShape, style, hazeState)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.textPrimary),
                enabled = enabled,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = resolvedTint,
        )
    }
}

@Composable
internal fun DaylinePageDots(
    totalCount: Int,
    activeIndex: Int,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val animated = motionEnabled()
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(totalCount) { index ->
            val width by animateDpAsState(
                targetValue = if (index == activeIndex) 20.dp else 6.dp,
                animationSpec = if (animated) spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow) else snap(),
                label = "OnboardingPageDotWidth",
            )
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(colors.textPrimary),
            )
        }
    }
}

@Composable
internal fun DaylineToast(
    visible: Boolean,
    message: String,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val animated = motionEnabled()
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (animated) {
            fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(260, easing = FastOutSlowInEasing)) { 8 }
        } else {
            androidx.compose.animation.EnterTransition.None
        },
        exit = if (animated) {
            fadeOut(tween(180)) +
                slideOutVertically(tween(180)) { -8 }
        } else {
            androidx.compose.animation.ExitTransition.None
        },
    ) {
        Box(
            modifier = Modifier
                .height(44.dp)
                .daylineGlass(CircleShape, DaylineGlassStyle.Bar, LocalDaylineHazeState.current),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.padding(start = 8.dp, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.accentAmber),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dl_check),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = colors.textOnLight,
                    )
                }
                Text(
                    text = message,
                    style = DayFramesTheme.typography.calloutMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

internal data class DaylineMoodDisplay(
    val emoji: String,
    val label: String,
)

@Composable
internal fun resolveMoodDisplay(moodKey: String?): DaylineMoodDisplay? {
    val normalized = moodKey?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val existing = MemoryMood.entries.find { it.name.equals(normalized, ignoreCase = true) }
    if (existing != null) {
        return DaylineMoodDisplay(existing.emoji, stringResource(existing.label))
    }
    return when (normalized.lowercase()) {
        "calm" -> DaylineMoodDisplay("😌", stringResource(R.string.mood_calm))
        "happy" -> DaylineMoodDisplay("😊", stringResource(R.string.mood_happy))
        "loved" -> DaylineMoodDisplay("🥰", stringResource(R.string.mood_loved))
        "firedup", "fired up", "fired_up" -> DaylineMoodDisplay("🔥", stringResource(R.string.mood_fired_up))
        "low" -> DaylineMoodDisplay("😢", stringResource(R.string.mood_low))
        "tired" -> DaylineMoodDisplay("😴", stringResource(R.string.mood_tired))
        "amazed", "excited" -> DaylineMoodDisplay("🤩", stringResource(R.string.mood_amazed))
        "flat" -> DaylineMoodDisplay("😐", stringResource(R.string.mood_flat))
        else -> DaylineMoodDisplay("😌", normalized)
    }
}
