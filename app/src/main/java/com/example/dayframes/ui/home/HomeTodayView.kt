package com.example.dayframes.ui.home

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dayframes.R
import com.example.dayframes.ui.components.DaylineGlassCard
import com.example.dayframes.ui.components.DaylineGlassStyle
import com.example.dayframes.ui.components.DaylineIconCircleButton
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.components.daylineGlass
import com.example.dayframes.ui.components.daylineHazeSource
import com.example.dayframes.ui.components.rememberDaylineHazeState
import com.example.dayframes.ui.components.resolveMoodDisplay
import com.example.dayframes.ui.theme.DayFramesTheme
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.PI

private sealed interface DayCircleEntry {
    data object Now : DayCircleEntry
    data class TodayMoment(val photo: JournalPhoto, val isLatest: Boolean) : DayCircleEntry
    data class PastDay(val date: LocalDate, val photo: JournalPhoto) : DayCircleEntry
}

internal enum class DaySegmentBucket(val labelRes: Int) {
    Morning(R.string.dayline_segment_morning),
    Afternoon(R.string.dayline_segment_afternoon),
    Evening(R.string.dayline_segment_evening),
    Night(R.string.dayline_segment_night),
}

internal data class DaySegmentGroup(
    val bucket: DaySegmentBucket,
    val photos: List<JournalPhoto>,
)

@Composable
internal fun DaylineHomeToday(
    today: LocalDate,
    state: JournalState,
    listState: LazyListState,
    motion: PhotoTransition,
    restoreFocus: String?,
    onFocusRestored: () -> Unit,
    onCamera: () -> Unit,
    onOpen: (JournalPhoto, Float) -> Unit,
    actions: MemoryActionState,
    modifier: Modifier = Modifier,
    /** 13E: backup could not reach the network; the banner takes the place of the day circles. */
    offline: Boolean = false,
) {
    val colors = DayFramesTheme.colors
    val insights = remember(state.photos, today) { computeJournalInsights(state.photos, today) }
    val todayMemories = insights.todayMemories

    val dayGroups = remember(state.photos) {
        state.photos.groupBy { it.date }.toSortedMap(compareByDescending { it }).entries.toList()
    }

    val circleEntries = remember(state.photos, todayMemories, today) {
        buildList {
            add(DayCircleEntry.Now)
            todayMemories.forEachIndexed { index, photo ->
                add(DayCircleEntry.TodayMoment(photo = photo, isLatest = index == 0))
            }
            state.photos
                .filter { it.date.isBefore(today) }
                .groupBy { it.date }
                .entries
                .sortedByDescending { it.key }
                .take(10)
                .forEach { (date, list) ->
                    list.firstOrNull()?.let { add(DayCircleEntry.PastDay(date, it)) }
                }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize(),
        // Figma Body: top 4, "Tab bar clearance" 104 after the last item (+16 gap).
        contentPadding = PaddingValues(top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space16),
    ) {
        item(key = "home-top-bar") {
            HomeTodayTopBar(
                streakDays = insights.streakDays,
                modifier = Modifier.padding(horizontal = DayFramesTheme.spacing.space20),
            )
        }

        if (offline) {
            item(key = "home-offline-banner") {
                HomeOfflineBanner(
                    modifier = Modifier.padding(horizontal = DayFramesTheme.spacing.space20),
                )
            }
        } else {
            item(key = "home-day-circles") {
                DayCirclesRow(
                    entries = circleEntries,
                    canAdd = !state.saving && !state.loading,
                    onAdd = onCamera,
                    onOpen = { photo -> onOpen(photo, listState.photoPosition(photo.id)) },
                )
            }
        }

        item(key = "home-day-header") {
            DaylineDayHeader(
                today = today,
                modifier = Modifier.padding(horizontal = DayFramesTheme.spacing.space20),
            )
        }

        if (state.loading) {
            item(key = "home-loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colors.textPrimary, strokeWidth = 2.dp)
                }
            }
        } else {
            if (todayMemories.isEmpty()) {
                item(key = "home-empty") {
                    HomeEmptyTodayCard(
                        firstDayEver = state.photos.isEmpty(),
                        enabled = !state.saving,
                        onCapture = onCamera,
                        modifier = Modifier.padding(horizontal = DayFramesTheme.spacing.space20),
                    )
                }
            }

            items(dayGroups, key = { (date, _) -> dayPostKey(date) }) { (date, photos) ->
                val position = { listState.photoPosition(dayPostKey(date)) }
                Column(verticalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space12)) {
                    if (date != today || date != dayGroups.first().key) {
                        DayPostHeader(
                            date = date,
                            count = photos.size,
                            modifier = Modifier.padding(horizontal = DayFramesTheme.spacing.space20),
                        )
                    }
                    DayPostMediaRow(
                        photos = photos,
                        motion = motion,
                        position = position,
                        restoreFocus = restoreFocus,
                        onFocusRestored = onFocusRestored,
                        onOpen = { photo -> onOpen(photo, position()) },
                        actions = actions,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTodayTopBar(
    streakDays: Int,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.dayline_wordmark),
            style = DayFramesTheme.typography.brandWordmark,
            color = colors.textPrimary,
        )
        if (streakDays > 0) {
            DaylineGlassCard(
                shape = CircleShape,
                style = DaylineGlassStyle.Card,
                contentPadding = PaddingValues(start = 3.dp, end = 13.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StreakFlame()
                    Text(
                        text = pluralStringResource(R.plurals.dayline_streak_days, streakDays, streakDays),
                        style = DayFramesTheme.typography.sectionLabel,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCirclesRow(
    entries: List<DayCircleEntry>,
    canAdd: Boolean,
    onAdd: () -> Unit,
    onOpen: (JournalPhoto) -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val is24Hour = DateFormat.is24HourFormat(context)
    val shortTimePattern = if (is24Hour) "H:mm" else "h:mm"
    val timeFormat = remember(locale, shortTimePattern) {
        DateTimeFormatter.ofPattern(shortTimePattern, locale)
    }
    val weekdayFormat = remember(locale) { DateTimeFormatter.ofPattern("EEE", locale) }

    LazyRow(
        contentPadding = PaddingValues(horizontal = DayFramesTheme.spacing.space20),
        horizontalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space16),
    ) {
        items(
            items = entries,
            key = { entry ->
                when (entry) {
                    DayCircleEntry.Now -> "circle-now"
                    is DayCircleEntry.TodayMoment -> "circle-today-${entry.photo.id}"
                    is DayCircleEntry.PastDay -> "circle-past-${entry.date}"
                }
            },
        ) { entry ->
            when (entry) {
                DayCircleEntry.Now -> NowAddTile(enabled = canAdd, onClick = onAdd)
                is DayCircleEntry.TodayMoment -> {
                    val label = entry.photo.capturedAt?.format(timeFormat) ?: stringResource(R.string.today)
                    MemoryStripTile(
                        photo = entry.photo,
                        label = label,
                        isLatest = entry.isLatest,
                        onClick = { onOpen(entry.photo) },
                    )
                }
                is DayCircleEntry.PastDay -> {
                    MemoryStripTile(
                        photo = entry.photo,
                        label = entry.date.format(weekdayFormat),
                        isLatest = false,
                        onClick = { onOpen(entry.photo) },
                    )
                }
            }
        }
    }
}

private val StoryCircleSize = 70.dp

@Composable
private fun NowAddTile(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val addLabel = stringResource(R.string.camera)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(StoryCircleSize)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.textPrimary),
                enabled = enabled,
                role = Role.Button,
                onClickLabel = addLabel,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .size(StoryCircleSize)
                .drawWithCache {
                    val strokeWidth = 1.5.dp.toPx()
                    val radius = (size.minDimension - strokeWidth) / 2f
                    val dashPeriod = (2f * PI.toFloat() * radius) / 24f
                    val stroke = Stroke(
                        width = strokeWidth,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(dashPeriod * 0.48f, dashPeriod * 0.52f),
                        ),
                    )
                    onDrawBehind {
                        drawCircle(color = colors.textPrimary, radius = radius, style = stroke)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_dl_plus),
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                tint = colors.textPrimary,
            )
        }
        Text(
            text = stringResource(R.string.dayline_now),
            style = DayFramesTheme.typography.timestamp.copy(fontSize = 13.sp, lineHeight = 17.sp),
            color = colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
private fun MemoryStripTile(
    photo: JournalPhoto,
    label: String,
    isLatest: Boolean,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val ringColor = if (isLatest) colors.accentAmber else colors.strokeHairline
    val ringStroke = if (isLatest) 2.dp else 1.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(StoryCircleSize)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.textPrimary),
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .size(StoryCircleSize)
                .border(ringStroke, ringColor, CircleShape)
                .padding(if (isLatest) 4.dp else ringStroke),
        ) {
            JournalImage(
                photo = photo,
                size = 256,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                scale = ContentScale.Crop,
                showVideoBadge = false,
                showLoadingIndicator = false,
            )
        }
        Text(
            text = label,
            style = DayFramesTheme.typography.timestamp.copy(fontSize = 13.sp, lineHeight = 17.sp),
            color = if (isLatest) colors.textPrimary else colors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DaylineDayHeader(
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("EEE, d MMM", locale) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(R.string.today),
            style = typography.displayLargeTitle,
            color = colors.textPrimary,
        )
        Text(
            text = today.format(dateFormat),
            style = typography.callout,
            color = colors.textSecondary,
        )
    }
}

/** 13E · Offline banner: glass capsule 44 pt, offline glyph 18 pt, Callout Medium. */
@Composable
private fun HomeOfflineBanner(
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .daylineGlass(CircleShape, DaylineGlassStyle.Card)
            .padding(start = 15.dp, end = 15.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_dl_offline),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colors.textPrimary,
        )
        Text(
            text = stringResource(R.string.home_offline_banner),
            style = DayFramesTheme.typography.calloutMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Figma "Empty State" (4C nothing captured yet today, 13B no photos yet, ever):
 * Glass/Card r28, 360 pt tall, pad 32, gap 16; 72 pt white-12% glyph; Title 2; Callout body; amber pill.
 */
@Composable
private fun HomeEmptyTodayCard(
    firstDayEver: Boolean,
    enabled: Boolean,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    DaylineGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 360.dp),
        shape = RoundedCornerShape(DayFramesTheme.radii.lg),
        style = DaylineGlassStyle.Card,
        contentPadding = PaddingValues(DayFramesTheme.spacing.space32),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space16),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(colors.bgGlassStrong),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_dl_camera),
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                    tint = colors.textPrimary,
                )
            }
            Text(
                text = stringResource(
                    if (firstDayEver) R.string.dayline_first_day_title else R.string.dayline_empty_today_title,
                ),
                style = typography.displayTitle2,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(
                    if (firstDayEver) R.string.dayline_first_day_body else R.string.dayline_empty_today_body,
                ),
                style = typography.callout,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 280.dp),
            )
            DaylinePillButton(
                label = stringResource(R.string.dayline_take_first_moment),
                onClick = onCapture,
                style = DaylinePillStyle.Amber,
                enabled = enabled,
            )
        }
    }
}

private fun dayPostKey(date: LocalDate): String = "home-day-post-$date"

@Composable
private fun DayPostHeader(
    date: LocalDate,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEyMMMd"), locale)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = DayFramesTheme.spacing.space8),
        horizontalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = date.format(dateFormat),
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = typography.headline,
            color = colors.textPrimary,
        )
        Text(
            text = pluralStringResource(R.plurals.dayline_moments_count, count, count),
            style = typography.timestamp,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun DayPostMediaRow(
    photos: List<JournalPhoto>,
    motion: PhotoTransition,
    position: () -> Float,
    restoreFocus: String?,
    onFocusRestored: () -> Unit,
    onOpen: (JournalPhoto) -> Unit,
    actions: MemoryActionState,
) {
    val spacing = DayFramesTheme.spacing
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val timePattern = DateFormat.getBestDateTimePattern(locale, if (DateFormat.is24HourFormat(context)) "Hm" else "hm")
    val timeFormat = remember(locale, timePattern) { DateTimeFormatter.ofPattern(timePattern, locale) }
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val availableWidth = (maxWidth - spacing.space20 * 2).coerceAtLeast(0.dp)
        // Leave the next card visible at the edge to show the row can scroll.
        val carouselWidth = (availableWidth * 0.82f).coerceAtMost(340.dp)
        val cardWidth = if (photos.size == 1) availableWidth.coerceAtMost(400.dp) else carouselWidth
        LazyRow(
            contentPadding = PaddingValues(horizontal = spacing.space20),
            horizontalArrangement = Arrangement.spacedBy(spacing.space12),
        ) {
            items(photos, key = { it.id }) { photo ->
                DayPostMediaCard(
                    photo = photo,
                    dateLabel = photo.date.format(dateFormat),
                    timeFormat = timeFormat,
                    motion = motion,
                    position = position,
                    restoreFocus = restoreFocus,
                    onFocusRestored = onFocusRestored,
                    onOpen = { onOpen(photo) },
                    actions = actions,
                    modifier = Modifier
                        .width(cardWidth)
                        .height(carouselWidth * 1.22f),
                )
            }
        }
    }
}

@Composable
private fun DayPostMediaCard(
    photo: JournalPhoto,
    dateLabel: String,
    timeFormat: DateTimeFormatter,
    motion: PhotoTransition,
    position: () -> Float,
    restoreFocus: String?,
    onFocusRestored: () -> Unit,
    onOpen: () -> Unit,
    actions: MemoryActionState,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val spacing = DayFramesTheme.spacing
    val time = photo.capturedAt?.format(timeFormat)
    val metadata = listOfNotNull(dateLabel, time).joinToString(" · ")
    val caption = photo.title?.trim()?.takeIf { it.isNotEmpty() }
    val mood = resolveMoodDisplay(photo.mood)
    val haze = rememberDaylineHazeState()
    val interaction = remember { MutableInteractionSource() }
    val focus = remember { FocusRequester() }
    val shape = RoundedCornerShape(DayFramesTheme.radii.xl)
    var menuExpanded by remember(photo.id) { mutableStateOf(false) }
    LaunchedEffect(restoreFocus == photo.id) {
        if (restoreFocus == photo.id) {
            withFrameNanos { }
            focus.requestFocus()
            onFocusRestored()
        }
    }

    Box(
        modifier = modifier
            .pressScale(interaction, pressedScale = 0.98f)
            .clip(shape)
            .background(colors.bgCard)
            .border(1.dp, colors.strokeHairline, shape)
            .focusRequester(focus)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.textPrimary),
                onClickLabel = if (photo.isVideo) stringResource(R.string.viewer_play) else null,
                role = Role.Button,
                onClick = onOpen,
            ),
    ) {
        Box(Modifier.matchParentSize().daylineHazeSource(haze)) {
            JournalImage(
                photo = photo,
                size = FeedImageSize,
                modifier = Modifier
                    .fillMaxSize()
                    .then(motion.bounds(photo))
                    .photoLayer(position) { if (motion.enabled) 0.65f else 0f }
                    .clearAndSetSemantics { },
                scale = ContentScale.Crop,
                showVideoBadge = false,
            )
        }

        if (photo.isVideo || photo.pinned) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(spacing.space12),
                horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (photo.isVideo) {
                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .daylineGlass(CircleShape, DaylineGlassStyle.OverMedia, haze)
                            .padding(horizontal = spacing.space8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.space4),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_dl_play),
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = colors.textPrimary,
                        )
                        photo.durationMs?.let { duration ->
                            Text(
                                text = formatVideoDuration(duration),
                                style = typography.badge,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
                if (photo.pinned) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dl_star_fill),
                        contentDescription = stringResource(R.string.dayline_favorites),
                        modifier = Modifier
                            .size(32.dp)
                            .daylineGlass(CircleShape, DaylineGlassStyle.OverMedia, haze)
                            .padding(spacing.space8),
                        tint = colors.accentAmber,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(spacing.space12),
        ) {
            DaylineIconCircleButton(
                icon = R.drawable.ic_dl_ellipsis,
                contentDescription = stringResource(R.string.memory_options),
                onClick = { menuExpanded = true },
                enabled = !actions.busy,
                size = 40.dp,
                iconSize = 16.dp,
                style = DaylineGlassStyle.OverMedia,
                hazeState = haze,
            )
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = Color.Transparent,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
            ) {
                MemoryOverflowMenu(
                    pinned = photo.pinned,
                    onEdit = {
                        menuExpanded = false
                        actions.selectOption(photo, MemoryOption.Edit)
                    },
                    onTogglePin = {
                        menuExpanded = false
                        actions.togglePin(photo)
                    },
                    onDelete = {
                        menuExpanded = false
                        actions.selectOption(photo, MemoryOption.Delete)
                    },
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.58f),
                        1f to Color.Black.copy(alpha = 0.86f),
                    ),
                )
                .padding(
                    start = spacing.space16,
                    end = spacing.space16,
                    top = spacing.space32,
                    bottom = spacing.space16,
                ),
            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.space4),
            ) {
                if (caption != null) {
                    Text(
                        text = caption,
                        style = typography.displayTitle2,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = metadata,
                    style = typography.footnote,
                    color = colors.textPrimary.copy(alpha = 0.90f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (mood != null) {
                Text(text = mood.emoji, fontSize = 20.sp)
            }
        }
    }
}

@Composable
internal fun DaylineMomentRow(
    photo: JournalPhoto,
    timeFormat: DateTimeFormatter,
    onClick: () -> Unit,
    metaOverride: String? = null,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val interaction = remember { MutableInteractionSource() }
    val caption = photo.title?.trim()?.takeIf { it.isNotEmpty() }
    val timeText = photo.capturedAt?.format(timeFormat)
    val placeText = photo.location?.trim()?.takeIf { it.isNotEmpty() }
    val meta = metaOverride ?: listOfNotNull(timeText, placeText).joinToString(" · ")
    val mood = resolveMoodDisplay(photo.mood)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.textPrimary),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = DayFramesTheme.spacing.space8),
        horizontalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        JournalImage(
            photo = photo,
            size = 180,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp)),
            scale = ContentScale.Crop,
            showVideoBadge = false,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (caption != null) {
                Text(
                    text = caption,
                    style = typography.calloutMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = typography.timestamp,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (mood != null) {
            DaylineGlassCard(
                shape = CircleShape,
                modifier = Modifier.size(36.dp),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = mood.emoji, fontSize = 18.sp)
                }
            }
        }
    }
}

internal fun groupByDaySegment(todayMemories: List<JournalPhoto>): List<DaySegmentGroup> {
    val chronological = todayMemories.sortedBy { it.capturedAt?.toInstant()?.toEpochMilli() ?: it.revision }
    val grouped = linkedMapOf<DaySegmentBucket, MutableList<JournalPhoto>>()
    for (photo in chronological) {
        val bucket = segmentForTime(photo.capturedAt)
        grouped.getOrPut(bucket) { mutableListOf() }.add(photo)
    }
    return grouped.map { (bucket, items) -> DaySegmentGroup(bucket, items) }
}

private fun segmentForTime(capturedAt: OffsetDateTime?): DaySegmentBucket {
    val hour = capturedAt?.hour ?: return DaySegmentBucket.Afternoon
    return when (hour) {
        in 5..11 -> DaySegmentBucket.Morning
        in 12..16 -> DaySegmentBucket.Afternoon
        in 17..20 -> DaySegmentBucket.Evening
        else -> DaySegmentBucket.Night
    }
}

internal fun formatVideoDuration(durationMs: Long?): String {
    val totalSeconds = ((durationMs ?: 0L) / 1000L).coerceAtLeast(0L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}
