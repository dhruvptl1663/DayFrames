package com.example.dayframes.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dayframes.R
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.theme.DayFramesTheme
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val CelebrationSeconds = 2.35f
private const val IgnitionSeconds = 0.58f

@Composable
internal fun StreakCelebrationScreen(
    increase: StreakIncrease,
    photos: List<JournalPhoto>,
    onContinue: () -> Unit,
) {
    val animated = motionEnabled()
    val timeline = remember(increase) { Animatable(if (animated) 0f else CelebrationSeconds) }
    LaunchedEffect(timeline, animated) {
        if (animated) {
            timeline.animateTo(CelebrationSeconds, tween(2_350, easing = LinearEasing))
        } else {
            timeline.snapTo(CelebrationSeconds)
        }
    }
    val time = timeline.asState()
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val week = remember(increase, photos) { computeJournalInsights(photos, increase.today).weekStrip }
    BackHandler(onBack = onContinue)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.dayline_wordmark),
            color = colors.textPrimary,
            style = typography.brandWordmark,
        )
        BoxWithConstraints(
            modifier = Modifier.weight(1f).widthIn(max = 408.dp).fillMaxWidth(),
        ) {
            val availableHeight = maxHeight
            val compact = maxHeight < 460.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = availableHeight)
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier.size(if (compact) 150.dp else 232.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    StreakBurst(time = time, modifier = Modifier.fillMaxSize())
                    StreakFlame(
                        modifier = Modifier.size(if (compact) 110.dp else 164.dp),
                        celebrationTime = time,
                    )
                }
                StreakCount(increase, time, compact)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        if (increase.days == 1) R.string.streak_celebration_started
                        else R.string.streak_celebration_extended,
                    ),
                    color = colors.textSecondary,
                    style = typography.callout,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer { alpha = streakBeat(time.value, 0.83f, 1.16f) },
                )
                Spacer(Modifier.height(if (compact) 20.dp else 32.dp))
                StreakWeek(week, increase, time)
            }
        }
        DaylinePillButton(
            label = stringResource(R.string.onboarding_continue),
            onClick = onContinue,
            style = DaylinePillStyle.Amber,
            modifier = Modifier.widthIn(max = 408.dp).fillMaxWidth(),
        )
    }
}

@Composable
private fun StreakCount(increase: StreakIncrease, time: State<Float>, compact: Boolean) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val label = pluralStringResource(R.plurals.streak_celebration_title, increase.days, increase.days)
    val roll = remember(time) { derivedStateOf { streakBeat(time.value, 0.52f, 0.95f) } }
    val rolling by remember(roll) { derivedStateOf { roll.value < 1f } }
    val countStyle = if (compact || increase.days >= 1000) {
        typography.displayFavorites.copy(fontSize = 72.sp, lineHeight = 76.sp)
    } else {
        typography.displayFavorites
    }

    Column(
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = label
            heading()
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.clipToBounds(), contentAlignment = Alignment.Center) {
            if (rolling) {
                Text(
                    text = formatter.format(increase.previousDays),
                    color = colors.textTertiary,
                    style = countStyle,
                    modifier = Modifier.graphicsLayer {
                        translationY = -size.height * roll.value
                        alpha = 1f - roll.value
                    },
                )
            }
            Text(
                text = formatter.format(increase.days),
                color = colors.accentAmber,
                style = countStyle,
                modifier = Modifier.graphicsLayer {
                    translationY = size.height * (1f - roll.value)
                    alpha = roll.value
                },
            )
        }
        Text(
            text = stringResource(R.string.streak_celebration_label),
            color = colors.textPrimary,
            style = typography.displayTitle2,
            modifier = Modifier.graphicsLayer { alpha = streakBeat(time.value, 0.72f, 1.04f) },
        )
    }
}

@Composable
private fun StreakWeek(week: List<DayRing>, increase: StreakIncrease, time: State<Float>) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val locale = LocalConfiguration.current.locales[0]
    val weekday = remember(locale) { DateTimeFormatter.ofPattern("EEEEE", locale) }
    val date = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    val earned = remember(time) { derivedStateOf { streakBeat(time.value, 1.04f, 1.35f) } }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val reveal = streakBeat(time.value, 0.88f, 1.24f)
                translationY = 12.dp.toPx() * (1f - reveal)
                alpha = reveal
            }
            .background(colors.bgRaised, RoundedCornerShape(22.dp))
            .border(1.dp, colors.strokeHairline, RoundedCornerShape(22.dp))
            .padding(horizontal = 10.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.streak_celebration_week),
            style = typography.sectionLabel,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 6.dp).semantics { heading() },
        )
        Row(Modifier.fillMaxWidth()) {
            week.forEach { day ->
                val saved = day.memory != null
                val justEarned = day.date == increase.earnedDate
                val description = stringResource(
                    if (saved) R.string.streak_celebration_captured else R.string.streak_celebration_blank,
                    day.date.format(date),
                )
                Column(
                    modifier = Modifier.weight(1f).clearAndSetSemantics { contentDescription = description },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = day.date.format(weekday),
                        style = typography.badge,
                        color = if (day.isToday) colors.textPrimary else colors.textTertiary,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .drawWithCache {
                                onDrawBehind {
                                    val fill = when {
                                        justEarned -> lerp(colors.bgControl, colors.accentAmber, earned.value)
                                        saved -> colors.accentAmberSoft
                                        else -> colors.bgControl
                                    }
                                    drawCircle(fill)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (saved) {
                            Icon(
                                painter = painterResource(R.drawable.ic_dl_check),
                                contentDescription = null,
                                tint = if (justEarned) colors.textOnLight else colors.accentAmber,
                                modifier = Modifier.size(13.dp).graphicsLayer {
                                    if (justEarned) {
                                        alpha = earned.value
                                        scaleX = 0.55f + earned.value * 0.45f
                                        scaleY = scaleX
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakBurst(time: State<Float>, modifier: Modifier = Modifier) {
    val amber = DayFramesTheme.colors.accentAmber
    Spacer(modifier.drawWithCache {
        val origin = Offset(size.width * 0.5f, size.height * 0.58f)
        val unit = size.minDimension
        val halo = Brush.radialGradient(
            colors = listOf(Color(0x42FF8439), Color(0x18FF8439), Color.Transparent),
            center = origin,
            radius = unit * 0.46f,
        )
        onDrawBehind {
            val seconds = time.value
            val ignition = streakBeat(seconds, 0.36f, 0.75f)
            val afterglow = 1f - streakBeat(seconds, 0.77f, 1.75f)
            drawCircle(halo, radius = unit * 0.46f, center = origin, alpha = ignition * (0.48f + 0.52f * afterglow))

            val ripple = streakBeat(seconds, IgnitionSeconds, 1.30f)
            drawCircle(
                color = amber.copy(alpha = 0.36f * ignition * (1f - ripple)),
                radius = unit * (0.17f + 0.23f * ripple),
                center = origin,
                style = Stroke(width = 1.dp.toPx()),
            )
            // Stagger the trails so the burst opens into a fan around the flame.
            repeat(15) { index ->
                val delay = (index % 5) * 0.043f
                val age = ((seconds - IgnitionSeconds - delay) / (0.76f + (index % 4) * 0.19f))
                    .coerceIn(0f, 1f)
                if (age > 0f && age < 1f) {
                    val angle = (-199f + index * 15.6f + (index % 3) * 3.5f) * PI.toFloat() / 180f
                    val direction = Offset(cos(angle), sin(angle))
                    val travel = 1f - (1f - age) * (1f - age)
                    val distance = unit * (0.10f + (0.26f + (index % 4) * 0.035f) * travel)
                    val head = origin + direction * distance + Offset(0f, -unit * 0.058f * age)
                    val alpha = (age * 7f).coerceAtMost(1f) * (1f - age) * (1f - age)
                    val ember = if (index % 3 == 0) Color(0xFFFF8A49) else amber
                    drawLine(
                        color = ember.copy(alpha = alpha * 0.50f),
                        start = head - direction * (unit * 0.048f * (1f - age)),
                        end = head,
                        strokeWidth = 1.25.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = ember.copy(alpha = alpha),
                        radius = unit * (0.004f + (index % 4) * 0.0018f) * (1f - 0.44f * age),
                        center = head,
                    )
                }
            }
        }
    })
}

internal fun streakBeat(seconds: Float, start: Float, end: Float): Float =
    FastOutSlowInEasing.transform(((seconds - start) / (end - start)).coerceIn(0f, 1f))
