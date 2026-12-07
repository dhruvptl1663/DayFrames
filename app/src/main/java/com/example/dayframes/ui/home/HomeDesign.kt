package com.example.dayframes.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dayframes.R
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.InterFont
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal enum class HomeFeedTab(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
) {
    Feed(R.drawable.ic_tab_grid, R.string.home_tab_all),
    Moods(R.drawable.ic_tab_moods, R.string.home_tab_moods),
    Timeline(R.drawable.ic_tab_timeline, R.string.home_tab_timeline),
}

internal enum class EditorialCardDensity {
    Large,
    Medium,
    Compact,
}

@Composable
internal fun JournalHomeTopBar(
    canAdd: Boolean,
    onGallery: () -> Unit,
    onCalendar: () -> Unit,
    onMenu: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 10.dp, top = 2.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TopActionIcon(
            icon = R.drawable.ic_photo,
            label = stringResource(R.string.gallery),
            enabled = canAdd,
            onClick = onGallery,
        )
        TopActionIcon(
            icon = R.drawable.ic_calendar,
            label = stringResource(R.string.nav_calendar),
            enabled = true,
            onClick = onCalendar,
        )
        TopActionIcon(
            icon = R.drawable.ic_home_menu,
            label = stringResource(R.string.home_actions),
            enabled = true,
            onClick = onMenu,
        )
    }
}

@Composable
private fun TopActionIcon(
    @DrawableRes icon: Int,
    label: String,
    enabled: Boolean,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val tint by animateMotionColor(
        when {
            !enabled -> DayFramesTheme.colors.homeInactiveIcon.copy(alpha = 0.45f)
            active -> Color.White
            else -> Color.White.copy(alpha = 0.92f)
        },
        label = "TopActionTint",
    )
    IconButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        modifier = Modifier.size(44.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = label,
            modifier = Modifier
                .size(21.dp)
                .pressScale(interaction, pressedScale = 0.84f, enabled = enabled),
            tint = tint,
        )
    }
}

@Composable
internal fun JournalHeroHeader(
    today: LocalDate,
    latest: JournalPhoto?,
    photoCount: Int,
    saving: Boolean,
    canAdd: Boolean,
    onOpenLatest: (JournalPhoto) -> Unit,
    onAdd: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("EEEE, d MMM", locale) }
    val dateLabel = today.format(dateFormat)
    val subtitle = if (photoCount > 0) {
        "$dateLabel  ·  ${pluralStringResource(R.plurals.calendar_memories, photoCount, photoCount)}"
    } else {
        "$dateLabel  ·  ${stringResource(R.string.home_empty_subtitle)}"
    }
    val addLabel = stringResource(if (saving) R.string.saving else R.string.home_add_frame)
    val latestLabel = stringResource(R.string.home_latest_memory)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Box(modifier = Modifier.size(78.dp)) {
            val avatarInteraction = remember { MutableInteractionSource() }
            val plusInteraction = remember { MutableInteractionSource() }
            if (latest != null) {
                JournalImage(
                    photo = latest,
                    size = 320,
                    modifier = Modifier
                        .size(74.dp)
                        .pressScale(avatarInteraction, pressedScale = 0.95f)
                        .clip(CircleShape)
                        .border(1.dp, colors.homeCardBorder, CircleShape)
                        .clickable(
                            interactionSource = avatarInteraction,
                            indication = ripple(color = Color.White),
                            role = Role.Button,
                            onClickLabel = latestLabel,
                        ) { onOpenLatest(latest) },
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .pressScale(avatarInteraction, pressedScale = 0.95f, enabled = canAdd)
                        .clip(CircleShape)
                        .background(colors.homeCard)
                        .border(1.dp, colors.homeCardBorder, CircleShape)
                        .clickable(
                            interactionSource = avatarInteraction,
                            indication = ripple(color = Color.White),
                            enabled = canAdd,
                            role = Role.Button,
                            onClickLabel = addLabel,
                            onClick = onAdd,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_camera),
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                        tint = Color.White.copy(alpha = 0.85f),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(28.dp)
                    .pressScale(plusInteraction, pressedScale = 0.86f, enabled = canAdd)
                    .clip(CircleShape)
                    .background(colors.homeCanvas)
                    .padding(2.5.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(
                        interactionSource = plusInteraction,
                        indication = ripple(color = Color.Black),
                        enabled = canAdd,
                        role = Role.Button,
                        onClickLabel = addLabel,
                        onClick = onAdd,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_home_plus),
                    contentDescription = if (latest != null) addLabel else null,
                    modifier = Modifier.size(13.dp),
                    tint = Color.Black,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.your_journal),
            color = Color.White,
            fontFamily = InterFont,
            fontWeight = FontWeight.Bold,
            fontSize = 29.sp,
            lineHeight = 33.sp,
            letterSpacing = (-0.7).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(3.dp))

        Text(
            text = subtitle,
            color = colors.homeSecondary,
            fontFamily = InterFont,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(14.dp))

        HomePillButton(
            label = addLabel,
            icon = R.drawable.ic_camera,
            enabled = canAdd,
            onClick = onAdd,
        )
    }
}

@Composable
internal fun HomePillButton(
    label: String,
    @DrawableRes icon: Int,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val contentColor by animateMotionColor(
        if (enabled) Color.White else colors.homeInactiveIcon,
        label = "PillContentColor",
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = CircleShape,
        color = colors.homePill,
        contentColor = contentColor,
        modifier = Modifier
            .heightIn(min = 38.dp)
            .pressScale(interaction, pressedScale = 0.95f, enabled = enabled),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                fontFamily = InterFont,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
internal fun HomeFeedTabRow(
    active: HomeFeedTab,
    onSelect: (HomeFeedTab) -> Unit,
) {
    val colors = DayFramesTheme.colors
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HomeFeedTab.entries.forEach { tab ->
                val selected = active == tab
                val label = stringResource(tab.label)
                val animated = motionEnabled()
                val tint by animateMotionColor(
                    if (selected) Color.White else colors.homeInactiveIcon,
                    label = "FeedTabTint",
                )
                val indicator by animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = if (animated) MotionSpecs.SnappySpring else snap(),
                    label = "FeedTabIndicator",
                )
                val tabInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = selected,
                            interactionSource = tabInteraction,
                            indication = ripple(color = Color.White),
                            role = Role.Tab,
                            onClick = { onSelect(tab) },
                        )
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(tab.icon),
                        contentDescription = null,
                        modifier = Modifier
                            .size(21.dp)
                            .pressScale(tabInteraction, pressedScale = 0.86f),
                        tint = tint,
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.dp)
                            .graphicsLayer {
                                alpha = indicator
                                scaleX = indicator
                            }
                            .background(Color.White),
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colors.homeDivider)
    }
}

@Composable
internal fun EditorialCardShell(
    modifier: Modifier = Modifier,
    density: EditorialCardDensity = EditorialCardDensity.Medium,
    cornerRadius: Dp = when (density) {
        EditorialCardDensity.Large -> 22.dp
        EditorialCardDensity.Medium -> 18.dp
        EditorialCardDensity.Compact -> 14.dp
    },
    topPill: (@Composable RowScope.() -> Unit)? = null,
    secondaryText: String?,
    primaryText: String,
    mediaContent: @Composable BoxScope.() -> Unit,
) {
    val colors = DayFramesTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val contentPadding = when (density) {
        EditorialCardDensity.Large -> 16.dp
        EditorialCardDensity.Medium -> 12.dp
        EditorialCardDensity.Compact -> 10.dp
    }
    val pillPadding = when (density) {
        EditorialCardDensity.Large -> 12.dp
        EditorialCardDensity.Medium -> 10.dp
        EditorialCardDensity.Compact -> 8.dp
    }
    val primarySize = when (density) {
        EditorialCardDensity.Large -> 17.sp
        EditorialCardDensity.Medium -> 14.sp
        EditorialCardDensity.Compact -> 12.sp
    }
    val primaryLineHeight = when (density) {
        EditorialCardDensity.Large -> 22.sp
        EditorialCardDensity.Medium -> 18.sp
        EditorialCardDensity.Compact -> 15.sp
    }
    val maxTitleLines = if (density == EditorialCardDensity.Compact) 1 else 2

    Box(
        modifier = modifier
            .shadow(
                elevation = 12.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.55f),
            )
            .clip(shape)
            .background(colors.homeCard)
            .border(1.dp, colors.homeCardBorder, shape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clearAndSetSemantics { },
        ) {
            mediaContent()
        }
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        0.76f to Color.Black.copy(alpha = 0.42f),
                        1.0f to Color.Black.copy(alpha = 0.80f),
                    ),
                ),
        )
        if (topPill != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(pillPadding)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.46f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    .padding(
                        horizontal = if (density == EditorialCardDensity.Compact) 7.dp else 9.dp,
                        vertical = if (density == EditorialCardDensity.Compact) 3.dp else 4.dp,
                    )
                    .clearAndSetSemantics { },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                content = topPill,
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = primaryText,
                color = Color.White,
                fontFamily = InterFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = primarySize,
                lineHeight = primaryLineHeight,
                maxLines = maxTitleLines,
                overflow = TextOverflow.Ellipsis,
            )
            if (density != EditorialCardDensity.Compact && !secondaryText.isNullOrBlank()) {
                Text(
                    text = secondaryText,
                    color = Color.White.copy(alpha = 0.72f),
                    fontFamily = InterFont,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun BoardPageHeader(
    photoCount: Int,
    canAdd: Boolean,
    onAdd: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    Column(Modifier.fillMaxWidth().background(colors.homeCanvas)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.photo_board),
                    color = Color.White,
                    fontFamily = InterFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    letterSpacing = (-0.5).sp,
                )
                if (photoCount > 0) {
                    Text(
                        text = pluralStringResource(R.plurals.calendar_memories, photoCount, photoCount),
                        color = colors.homeSecondary,
                        fontFamily = InterFont,
                        fontWeight = FontWeight.Normal,
                        fontSize = 13.sp,
                    )
                }
            }
            HomePillButton(
                label = stringResource(R.string.home_add_frame),
                icon = R.drawable.ic_camera,
                enabled = canAdd,
                onClick = onAdd,
            )
        }
        HorizontalDivider(thickness = 1.dp, color = colors.homeDivider)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeSourceSheet(
    title: String,
    onDismiss: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.homeSheet,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        scrimColor = Color.Black.copy(alpha = 0.58f),
        dragHandle = { HomeSheetHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                color = Color.White,
                fontFamily = InterFont,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            HomeSheetButton(
                icon = R.drawable.ic_camera,
                label = stringResource(R.string.camera),
                primary = true,
                modifier = Modifier.enterSoftly(index = 0),
                onClick = onCamera,
            )
            HomeSheetButton(
                icon = R.drawable.ic_photo,
                label = stringResource(R.string.gallery),
                primary = false,
                modifier = Modifier.enterSoftly(index = 1),
                onClick = onGallery,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeQuickMenuSheet(
    onDismiss: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onBoard: () -> Unit,
    onCalendar: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.homeSheet,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        scrimColor = Color.Black.copy(alpha = 0.58f),
        dragHandle = { HomeSheetHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.home_actions),
                color = Color.White,
                fontFamily = InterFont,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )
            HomeMenuRow(R.drawable.ic_camera, stringResource(R.string.camera), modifier = Modifier.enterSoftly(0), onClick = onCamera)
            HomeMenuRow(R.drawable.ic_photo, stringResource(R.string.gallery), modifier = Modifier.enterSoftly(1), onClick = onGallery)
            HomeMenuRow(R.drawable.ic_photo_board, stringResource(R.string.open_photo_board), modifier = Modifier.enterSoftly(2), onClick = onBoard)
            HomeMenuRow(R.drawable.ic_calendar, stringResource(R.string.nav_calendar), modifier = Modifier.enterSoftly(3), onClick = onCalendar)
        }
    }
}

@Composable
internal fun HomeSheetHandle() {
    Spacer(
        modifier = Modifier
            .padding(top = 10.dp, bottom = 10.dp)
            .size(34.dp, 4.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.22f)),
    )
}

@Composable
private fun HomeSheetButton(
    @DrawableRes icon: Int,
    label: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(16.dp),
        color = if (primary) Color.White else colors.homePill,
        contentColor = if (primary) Color.Black else Color.White,
        border = if (primary) null else BorderStroke(1.dp, colors.homeCardBorder),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .pressScale(interaction, pressedScale = 0.97f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(painterResource(icon), null, Modifier.size(20.dp))
            Text(
                text = label,
                fontFamily = InterFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
            )
        }
    }
}

@Composable
internal fun HomeMenuRow(
    @DrawableRes icon: Int,
    label: String,
    tint: Color = Color.White,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.97f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = tint),
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = 50.dp)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = tint,
        )
        Text(
            text = label,
            color = tint,
            fontFamily = InterFont,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
        )
    }
}
