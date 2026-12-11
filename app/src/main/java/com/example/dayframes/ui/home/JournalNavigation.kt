package com.example.dayframes.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.dayframes.R
import com.example.dayframes.ui.components.DaylineGlassStyle
import com.example.dayframes.ui.components.LocalDaylineHazeState
import com.example.dayframes.ui.components.daylineGlass
import com.example.dayframes.ui.components.dropShadow
import androidx.compose.foundation.layout.fillMaxSize
import com.example.dayframes.ui.theme.DayFramesTheme

internal enum class JournalTab(val label: Int, @DrawableRes val icon: Int) {
    Home(R.string.nav_home, R.drawable.ic_dl_house),
    Profile(R.string.profile, R.drawable.ic_dl_person),
    // Kept so Android can deserialize tabs saved by earlier versions.
    Board(R.string.photo_board, R.drawable.ic_dl_memories),
    Timeline(R.string.nav_timeline, R.drawable.ic_dl_memories),
    Calendar(R.string.nav_calendar, R.drawable.ic_dl_calendar),
}

@Composable
internal fun JournalNavigation(
    active: JournalTab,
    onSelect: (JournalTab) -> Unit,
    canAdd: Boolean,
    onAdd: () -> Unit,
    addLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            )
            .padding(horizontal = DayFramesTheme.spacing.space20)
            .padding(bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Figma Tab Bar: Glass/Bar — #141416, blur 40, hairline, y12 r32 shadow, 68 high, radius 999.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .daylineGlass(CircleShape, DaylineGlassStyle.Bar, LocalDaylineHazeState.current),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = DayFramesTheme.spacing.space16)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Equal-weight sides keep the add button centered with two tabs left and one right.
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                    NavTabItem(
                        tab = JournalTab.Home,
                        selected = active == JournalTab.Home,
                        onClick = { onSelect(JournalTab.Home) },
                    )
                    NavTabItem(
                        tab = JournalTab.Calendar,
                        selected = active == JournalTab.Calendar,
                        onClick = { onSelect(JournalTab.Calendar) },
                    )
                }

                val fabInteraction = remember { MutableInteractionSource() }
                val fabScale = rememberPressScale(fabInteraction, pressedScale = 0.90f, enabled = canAdd)
                val fabAlpha = if (canAdd) 1f else 0.45f
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            scaleX = fabScale
                            scaleY = fabScale
                            alpha = fabAlpha
                        }
                        .dropShadow(CircleShape, Color.Black.copy(alpha = 0.55f), offsetY = 8.dp, blur = 24.dp)
                        .clip(CircleShape)
                        .background(colors.bgInverse)
                        .clickable(
                            interactionSource = fabInteraction,
                            indication = ripple(bounded = true, color = colors.textOnLight),
                            enabled = canAdd,
                            role = Role.Button,
                            onClickLabel = addLabel,
                            onClick = onAdd,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dl_plus),
                        contentDescription = addLabel,
                        modifier = Modifier.size(26.dp),
                        tint = colors.textOnLight,
                    )
                }

                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center) {
                    NavTabItem(
                        tab = JournalTab.Profile,
                        selected = active == JournalTab.Profile,
                        onClick = { onSelect(JournalTab.Profile) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NavTabItem(
    tab: JournalTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interaction, pressedScale = 0.88f)
    val animated = motionEnabled()
    val selectScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = if (animated) MotionSpecs.TactileSpring else snap(),
        label = "NavTabScale",
    )
    val tint by animateMotionColor(
        if (selected) colors.textPrimary else colors.textIdle,
        label = "NavTabTint",
    )
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = ripple(bounded = true, radius = 26.dp, color = colors.textPrimary),
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(tab.icon),
            contentDescription = stringResource(tab.label),
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    val combined = pressScale * selectScale
                    scaleX = combined
                    scaleY = combined
                },
            tint = tint,
        )
    }
}
