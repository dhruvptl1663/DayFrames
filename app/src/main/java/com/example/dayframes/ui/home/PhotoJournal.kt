package com.example.dayframes.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dayframes.R
import com.example.dayframes.ui.camera.MemoryMood
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.InterFont
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun PhotoJournal(
    photos: List<JournalPhoto>,
    today: LocalDate,
    listState: LazyListState,
    modifier: Modifier,
    motion: PhotoTransition,
    restoreFocus: String?,
    onFocusRestored: () -> Unit,
    onOpen: (JournalPhoto, Float) -> Unit,
    onOptions: (JournalPhoto) -> Unit,
) {
    val colors = DayFramesTheme.colors
    val hero = photos.firstOrNull() ?: return
    val rest = photos.drop(1)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
    ) {
        item(key = "hero-${hero.id}") {
            HeroMemoryPost(
                photo = hero,
                today = today,
                motion = motion,
                position = { listState.photoPosition(hero.id) },
                restoreFocus = restoreFocus,
                onFocusRestored = onFocusRestored,
                modifier = Modifier.animateItem(),
                onOpen = { onOpen(it, listState.photoPosition(it.id)) },
            )
        }

        itemsIndexed(rest, key = { _, item -> item.id }) { _, photo ->
            FeedMemoryPost(
                photo = photo,
                today = today,
                motion = motion,
                position = { listState.photoPosition(photo.id) },
                restoreFocus = restoreFocus,
                onFocusRestored = onFocusRestored,
                modifier = Modifier.animateItem(),
                onOpen = { onOpen(it, listState.photoPosition(it.id)) },
                onOptions = onOptions,
            )
        }
    }
}

@Composable
internal fun HomeTopBar(
    onNotifications: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val animated = motionEnabled()
    val bellInteraction = remember { MutableInteractionSource() }
    val bellAngle = remember { Animatable(0f) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            color = Color.White,
            fontFamily = InterFont,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            letterSpacing = (-0.4).sp,
            modifier = Modifier.align(Alignment.Center),
        )
        IconButton(
            onClick = {
                if (animated) {
                    scope.launch {
                        bellAngle.snapTo(0f)
                        bellAngle.animateTo(-14f, tween(70))
                        bellAngle.animateTo(12f, tween(90))
                        bellAngle.animateTo(-6f, tween(80))
                        bellAngle.animateTo(0f, tween(90))
                    }
                }
                onNotifications()
            },
            interactionSource = bellInteraction,
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_notifications),
                contentDescription = stringResource(R.string.notifications),
                modifier = Modifier
                    .size(22.dp)
                    .pressScale(bellInteraction, pressedScale = 0.84f)
                    .graphicsLayer { rotationZ = bellAngle.value },
                tint = Color.White,
            )
        }
    }
}

@Composable
internal fun HomeSectionTabs(
    activeTab: JournalTab,
    onSelect: (JournalTab) -> Unit,
) {
    val tabs = listOf(
        JournalTab.Home to R.string.discover,
        JournalTab.Board to R.string.tab_board,
        JournalTab.Calendar to R.string.nav_calendar,
    )
    val animated = motionEnabled()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .padding(top = 2.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.Start),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { (tab, labelRes) ->
            val selected = activeTab == tab
            val interaction = remember { MutableInteractionSource() }
            val color by animateMotionColor(
                if (selected) Color.White else Color.White.copy(alpha = 0.48f),
                label = "SectionTabColor",
            )
            val indicator by animateFloatAsState(
                targetValue = if (selected) 1f else 0f,
                animationSpec = if (animated) MotionSpecs.SnappySpring else snap(),
                label = "SectionTabIndicator",
            )
            Column(
                modifier = Modifier
                    .pressScale(interaction, pressedScale = 0.94f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(color = Color.White),
                        role = Role.Tab,
                        onClick = { onSelect(tab) },
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(labelRes),
                    color = color,
                    fontFamily = InterFont,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(2.dp)
                        .graphicsLayer {
                            alpha = indicator.coerceIn(0f, 1f)
                            scaleX = indicator.coerceAtLeast(0f)
                        }
                        .clip(CircleShape)
                        .background(Color.White),
                )
            }
        }
    }
}

@Composable
private fun HeroMemoryPost(
    photo: JournalPhoto,
    today: LocalDate,
    motion: PhotoTransition,
    position: () -> Float,
    restoreFocus: String?,
    onFocusRestored: () -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (JournalPhoto) -> Unit,
) {
    val colors = DayFramesTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(restoreFocus == photo.id) {
        if (restoreFocus == photo.id) {
            withFrameNanos { }
            focus.requestFocus()
            onFocusRestored()
        }
    }

    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val weekdayFormat = remember(locale) { DateTimeFormatter.ofPattern("EEEE", locale) }
    val timeFormat = remember(locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale) }
    val mood = MemoryMood.entries.find { it.name == photo.mood }
    val caption = photo.title?.trim()?.takeIf { it.isNotEmpty() }
    val place = photo.location?.trim()?.takeIf { it.isNotEmpty() }
    val dateText = if (photo.date == today) stringResource(R.string.today) else photo.date.format(dateFormat)
    val metaLine = listOfNotNull(
        if (caption != null) dateText else photo.date.format(weekdayFormat),
        place,
        photo.capturedAt?.format(timeFormat),
    ).joinToString("  ·  ")
    val shape = RoundedCornerShape(26.dp)
    val cardInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.90f)
                .pressScale(cardInteraction, pressedScale = 0.98f)
                .shadow(
                    elevation = 12.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = Color.Black.copy(alpha = 0.55f),
                )
                .clip(shape)
                .background(colors.homeCard)
                .border(1.dp, colors.homeCardBorder, shape)
                .focusRequester(focus)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = ripple(color = Color.White),
                    role = Role.Button,
                ) { onOpen(photo) }
                .semantics(mergeDescendants = true) {
                    contentDescription = listOfNotNull(caption, metaLine).joinToString(", ")
                },
        ) {
            JournalImage(
                photo = photo,
                size = FeedImageSize,
                modifier = Modifier
                    .fillMaxSize()
                    .then(motion.bounds(photo))
                    .photoLayer(position) { if (motion.enabled) 0.65f else 0f }
                    .clearAndSetSemantics { },
                scale = ContentScale.Crop,
            )

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.45f),
                            ),
                        ),
                    ),
            )

            if (mood != null) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.48f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp),
                ) {
                    Text(
                        text = "${mood.emoji} ${stringResource(mood.label)}",
                        color = Color.White,
                        fontFamily = InterFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = caption ?: dateText,
                color = Color.White,
                fontFamily = InterFont,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = metaLine,
                color = colors.homeSecondary,
                fontFamily = InterFont,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FeedMemoryPost(
    photo: JournalPhoto,
    today: LocalDate,
    motion: PhotoTransition,
    position: () -> Float,
    restoreFocus: String?,
    onFocusRestored: () -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (JournalPhoto) -> Unit,
    onOptions: (JournalPhoto) -> Unit,
) {
    val colors = DayFramesTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(restoreFocus == photo.id) {
        if (restoreFocus == photo.id) {
            withFrameNanos { }
            focus.requestFocus()
            onFocusRestored()
        }
    }

    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val weekdayFormat = remember(locale) { DateTimeFormatter.ofPattern("EEEE", locale) }
    val timeFormat = remember(locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale) }
    val mood = MemoryMood.entries.find { it.name == photo.mood }
    val caption = photo.title?.trim()?.takeIf { it.isNotEmpty() }
    val place = photo.location?.trim()?.takeIf { it.isNotEmpty() }
    val dateLabel = if (photo.date == today) stringResource(R.string.today) else photo.date.format(dateFormat)
    val subLine = listOfNotNull(
        place ?: photo.date.format(weekdayFormat),
        photo.capturedAt?.format(timeFormat),
    ).joinToString(" · ")
    val shape = RoundedCornerShape(26.dp)
    val cardInteraction = remember { MutableInteractionSource() }
    val optionsInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.homePill)
                    .border(0.75.dp, colors.homeCardBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (mood != null) {
                    Text(text = mood.emoji, fontSize = 16.sp)
                } else {
                    Text(
                        text = photo.date.dayOfMonth.toString(),
                        color = Color.White,
                        fontFamily = InterFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = dateLabel,
                    color = Color.White,
                    fontFamily = InterFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
                Text(
                    text = subLine,
                    color = colors.homeSecondary,
                    fontFamily = InterFont,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = { onOptions(photo) },
                interactionSource = optionsInteraction,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.memory_more),
                    contentDescription = stringResource(R.string.memory_options),
                    modifier = Modifier
                        .size(18.dp)
                        .pressScale(optionsInteraction, pressedScale = 0.84f),
                    tint = colors.homeSecondary,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.95f)
                .pressScale(cardInteraction, pressedScale = 0.98f)
                .clip(shape)
                .background(colors.homeCard)
                .focusRequester(focus)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = ripple(color = Color.White),
                    role = Role.Button,
                ) { onOpen(photo) }
                .semantics(mergeDescendants = true) {
                    contentDescription = listOfNotNull(caption, dateLabel, subLine).joinToString(", ")
                },
        ) {
            JournalImage(
                photo = photo,
                size = FeedImageSize,
                modifier = Modifier
                    .fillMaxSize()
                    .then(motion.bounds(photo))
                    .photoLayer(position) { if (motion.enabled) 0.65f else 0f }
                    .clearAndSetSemantics { },
                scale = ContentScale.Crop,
            )
        }

        if (caption != null) {
            Text(
                text = caption,
                color = Color.White,
                fontFamily = InterFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
        } else {
            Spacer(Modifier.height(10.dp))
        }
    }
}
