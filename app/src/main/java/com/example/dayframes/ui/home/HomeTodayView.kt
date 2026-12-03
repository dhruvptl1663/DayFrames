package com.example.dayframes.ui.home

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dayframes.R
import com.example.dayframes.ui.components.DaylineGlassCard
import com.example.dayframes.ui.components.DaylineIconCircleButton
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.components.resolveMoodDisplay
import com.example.dayframes.ui.components.topInnerHighlight
import com.example.dayframes.ui.theme.DayFramesTheme
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    onCalendar: () -> Unit,
    onPrivacyMenu: () -> Unit,
    onOpen: (JournalPhoto, Float) -> Unit,
    onEdit: (JournalPhoto) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val insights = remember(state.photos, today) { computeJournalInsights(state.photos, today) }
    val todayMemories = insights.todayMemories
    val hero = todayMemories.firstOrNull()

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

    val segmentGroups = remember(todayMemories) {
        if (todayMemories.size <= 1) emptyList() else groupByDaySegment(todayMemories)
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgBase),
        contentPadding = PaddingValues(top = 4.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space16),
    ) {
        item(key = "home-top-bar") {
            HomeTodayTopBar(
                onCalendar = onCalendar,
                onPrivacyMenu = onPrivacyMenu,
                modifier = Modifier.padding(horizontal = DayFramesTheme.spacing.space20),
            )
        }

        item(key = "home-day-circles") {
            DayCirclesRow(
                entries = circleEntries,
                canAdd = !state.saving && !state.loading,
                onAdd = onCamera,
                onOpen = { photo -> onOpen(photo, listState.photoPosition(photo.id)) },
            )
        }

        item(key = "home-day-header") {
            DaylineDayHeader(
                today = today,
                streakDays = insights.streakDays,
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
        } else if (hero == null) {
            item(key = "home-empty") {
                HomeEmptyTodayCard(
                    firstDayEver = state.photos.isEmpty(),
                    enabled = !state.saving,
                    onCapture = onCamera,
                    modifier = Modifier.padding(horizontal = DayFramesTheme.spacing.space20),
                )
            }
        } else {
            item(key = "home-moment-stack-${hero.id}") {
                val peeks = remember(todayMemories) { todayMemories.drop(1).take(2) }
                MomentStackSection(
                    hero = hero,
                    peeks = peeks,
                    todayCount = todayMemories.size,
                    motion = motion,
                    position = { listState.photoPosition(hero.id) },
                    restoreFocus = restoreFocus,
                    onFocusRestored = onFocusRestored,
                    onOpen = { onOpen(hero, listState.photoPosition(hero.id)) },
                    modifier = Modifier.padding(horizontal = DayFramesTheme.spacing.space20),
                )
            }

            item(key = "home-caption-pills-${hero.id}") {
                CaptionPillsBar(
                    photo = hero,
                    onEdit = { onEdit(hero) },
                    modifier = Modifier.padding(horizontal = DayFramesTheme.spacing.space20),
                )
            }

            if (segmentGroups.isNotEmpty()) {
                item(key = "home-earlier-today") {
                    EarlierTodaySection(
                        totalCount = todayMemories.size,
                        groups = segmentGroups,
                        onOpen = { photo -> onOpen(photo, listState.photoPosition(photo.id)) },
                        modifier = Modifier.padding(horizontal = DayFramesTheme.spacing.space20),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTodayTopBar(
    onCalendar: () -> Unit,
    onPrivacyMenu: () -> Unit,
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
        Row(
            horizontalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DaylineIconCircleButton(
                icon = R.drawable.ic_dl_calendar,
                contentDescription = stringResource(R.string.nav_calendar),
                onClick = onCalendar,
            )
            DaylineIconCircleButton(
                icon = R.drawable.ic_dl_lock,
                contentDescription = stringResource(R.string.dayline_privacy_sheet_title),
                onClick = onPrivacyMenu,
            )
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
        horizontalArrangement = Arrangement.spacedBy(14.dp),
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
                DayCircleEntry.Now -> NowAddCircle(enabled = canAdd, onClick = onAdd)
                is DayCircleEntry.TodayMoment -> {
                    val label = entry.photo.capturedAt?.format(timeFormat) ?: stringResource(R.string.today)
                    PhotoDayCircle(
                        photo = entry.photo,
                        label = label,
                        isLatest = entry.isLatest,
                        onClick = { onOpen(entry.photo) },
                    )
                }
                is DayCircleEntry.PastDay -> {
                    PhotoDayCircle(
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

@Composable
private fun NowAddCircle(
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
            .width(64.dp)
            .pressScale(interaction, pressedScale = 0.92f, enabled = enabled)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = addLabel,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 1.5.dp.toPx()
                drawCircle(
                    color = colors.textPrimary,
                    radius = (size.minDimension - strokePx) / 2f,
                    style = Stroke(
                        width = strokePx,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                    ),
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_dl_plus),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = colors.textPrimary,
            )
        }
        Text(
            text = stringResource(R.string.dayline_now),
            style = DayFramesTheme.typography.timestamp,
            color = colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
private fun PhotoDayCircle(
    photo: JournalPhoto,
    label: String,
    isLatest: Boolean,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val ringColor = if (isLatest) colors.accentAmber else colors.strokeHairline
    val ringStroke = if (isLatest) 2.dp else 1.dp
    val innerSize = if (isLatest) 56.dp else 62.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(64.dp)
            .pressScale(interaction, pressedScale = 0.92f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .border(ringStroke, ringColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            JournalImage(
                photo = photo,
                size = 220,
                modifier = Modifier
                    .size(innerSize)
                    .clip(CircleShape),
                scale = ContentScale.Crop,
                showVideoBadge = false,
            )
        }
        Text(
            text = label,
            style = DayFramesTheme.typography.timestamp,
            color = if (isLatest) colors.textPrimary else colors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DaylineDayHeader(
    today: LocalDate,
    streakDays: Int,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("EEE, d MMM", locale) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
        if (streakDays > 0) {
            DaylineGlassCard(
                shape = CircleShape,
                modifier = Modifier.height(32.dp),
                contentPadding = PaddingValues(horizontal = DayFramesTheme.spacing.space12),
            ) {
                Row(
                    modifier = Modifier.height(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dl_flame),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = colors.accentAmber,
                    )
                    Text(
                        text = pluralStringResource(R.plurals.dayline_streak_days, streakDays, streakDays),
                        style = typography.sectionLabel,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}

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

@Composable
private fun MomentStackSection(
    hero: JournalPhoto,
    peeks: List<JournalPhoto>,
    todayCount: Int,
    motion: PhotoTransition,
    position: () -> Float,
    restoreFocus: String?,
    onFocusRestored: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val cardHeight = 380.dp
    val peekStep = 12.dp
    val totalHeight = cardHeight + peekStep * peeks.size

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight),
    ) {
        if (peeks.size >= 2) {
            val back = peeks[1]
            JournalImage(
                photo = back,
                size = FeedImageSize,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(cardHeight)
                    .align(Alignment.TopCenter)
                    .shadow(20.dp, RoundedCornerShape(DayFramesTheme.radii.lg), ambientColor = Color.Black)
                    .alpha(0.40f)
                    .clip(RoundedCornerShape(DayFramesTheme.radii.lg)),
                scale = ContentScale.Crop,
                showVideoBadge = false,
            )
        }
        if (peeks.isNotEmpty()) {
            val frontPeek = peeks[0]
            val peekTop = if (peeks.size >= 2) 12.dp else 0.dp
            JournalImage(
                photo = frontPeek,
                size = FeedImageSize,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = peekTop, start = 12.dp, end = 12.dp)
                    .height(cardHeight)
                    .align(Alignment.TopCenter)
                    .shadow(20.dp, RoundedCornerShape(30.dp), ambientColor = Color.Black)
                    .alpha(0.70f)
                    .clip(RoundedCornerShape(30.dp)),
                scale = ContentScale.Crop,
                showVideoBadge = false,
            )
        }

        HeroMomentCard(
            photo = hero,
            todayCount = todayCount,
            motion = motion,
            position = position,
            restoreFocus = restoreFocus,
            onFocusRestored = onFocusRestored,
            onOpen = onOpen,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = peekStep * peeks.size)
                .height(cardHeight)
                .align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun HeroMomentCard(
    photo: JournalPhoto,
    todayCount: Int,
    motion: PhotoTransition,
    position: () -> Float,
    restoreFocus: String?,
    onFocusRestored: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val timePattern = DateFormat.getBestDateTimePattern(locale, if (DateFormat.is24HourFormat(context)) "Hm" else "hm")
    val timeFormat = remember(locale, timePattern) { DateTimeFormatter.ofPattern(timePattern, locale) }

    val focus = remember { FocusRequester() }
    LaunchedEffect(restoreFocus == photo.id) {
        if (restoreFocus == photo.id) {
            withFrameNanos { }
            focus.requestFocus()
            onFocusRestored()
        }
    }

    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(DayFramesTheme.radii.xl)
    val caption = photo.title?.trim()?.takeIf { it.isNotEmpty() }
    val place = photo.location?.trim()?.takeIf { it.isNotEmpty() }
    val timeLabel = photo.capturedAt?.format(timeFormat) ?: stringResource(R.string.today)
    val mood = resolveMoodDisplay(photo.mood)

    Box(
        modifier = modifier
            .pressScale(interaction, pressedScale = 0.98f)
            .clip(shape)
            .background(colors.bgCard)
            .focusRequester(focus)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.textPrimary),
                role = Role.Button,
                onClick = onOpen,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = listOfNotNull(caption, timeLabel, place).joinToString(", ")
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
            showVideoBadge = false,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.15f),
                        1.0f to Color.Black.copy(alpha = 0.82f),
                    ),
                ),
        )

        DaylineGlassCard(
            shape = CircleShape,
            containerColor = colors.bgScrim,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .height(32.dp),
            contentPadding = PaddingValues(horizontal = DayFramesTheme.spacing.space12),
        ) {
            Row(
                modifier = Modifier.height(32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_dl_photo),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.dayline_today_count, todayCount),
                    style = typography.sectionLabel,
                    color = colors.textPrimary,
                )
            }
        }

        if (photo.isVideo || photo.pinned) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (photo.pinned) {
                    DaylineGlassCard(
                        shape = CircleShape,
                        containerColor = colors.bgScrim,
                        modifier = Modifier.size(28.dp),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_dl_star_fill),
                                contentDescription = stringResource(R.string.dayline_favorites),
                                modifier = Modifier.size(13.dp),
                                tint = colors.accentAmber,
                            )
                        }
                    }
                }
                if (photo.isVideo) {
                    DaylineGlassCard(
                        shape = CircleShape,
                        containerColor = colors.bgScrim,
                        modifier = Modifier.height(28.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.height(28.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_dl_play),
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = colors.textPrimary,
                            )
                            Text(
                                text = formatVideoDuration(photo.durationMs),
                                style = typography.badge,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = DayFramesTheme.spacing.space20)
                .padding(bottom = DayFramesTheme.spacing.space24),
            horizontalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space12),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space4),
            ) {
                if (caption != null) {
                    Text(
                        text = caption,
                        style = typography.headline,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = timeLabel,
                        style = typography.calloutMedium,
                        color = colors.textPrimary,
                    )
                    if (place != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space4),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_dl_pin),
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = colors.textSecondary,
                            )
                            Text(
                                text = place,
                                style = typography.footnote,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (mood != null) {
                DaylineGlassCard(
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = mood.emoji,
                            fontSize = 20.sp,
                        )
                    }
                }
            }
        }

        if (photo.isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = DayFramesTheme.spacing.space20, vertical = 10.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(colors.bgGlassStrong),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.36f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(colors.textPrimary),
                )
            }
        }
    }
}

@Composable
private fun CaptionPillsBar(
    photo: JournalPhoto,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val caption = photo.title?.trim()?.takeIf { it.isNotEmpty() }
    val mood = resolveMoodDisplay(photo.mood)
    DaylineGlassCard(
        shape = CircleShape,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DaylinePillButton(
                label = caption ?: stringResource(R.string.dayline_add_caption_pill),
                onClick = onEdit,
                style = DaylinePillStyle.Glass,
                modifier = Modifier.weight(1f),
            )
            DaylinePillButton(
                label = mood?.label ?: stringResource(R.string.dayline_add_mood_pill),
                leadingEmoji = mood?.emoji,
                onClick = onEdit,
                style = DaylinePillStyle.Glass,
            )
        }
    }
}

@Composable
private fun EarlierTodaySection(
    totalCount: Int,
    groups: List<DaySegmentGroup>,
    onOpen: (JournalPhoto) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val timePattern = DateFormat.getBestDateTimePattern(locale, if (DateFormat.is24HourFormat(context)) "Hm" else "hm")
    val timeFormat = remember(locale, timePattern) { DateTimeFormatter.ofPattern(timePattern, locale) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space12),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.dayline_earlier_today),
                style = typography.sectionLabel,
                color = colors.textSecondary,
            )
            Text(
                text = pluralStringResource(R.plurals.dayline_moments_count, totalCount, totalCount),
                style = typography.timestamp,
                color = colors.textTertiary,
            )
        }

        Surface(
            shape = RoundedCornerShape(DayFramesTheme.radii.lg),
            color = colors.bgRaised,
            border = BorderStroke(1.dp, colors.strokeHairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DayFramesTheme.spacing.space16),
                verticalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space4),
            ) {
                groups.forEachIndexed { index, group ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            thickness = 1.dp,
                            color = colors.strokeHairline,
                        )
                    }
                    DaySegmentHeader(group = group, timeFormat = timeFormat)
                    group.photos.forEach { photo ->
                        DaylineMomentRow(
                            photo = photo,
                            timeFormat = timeFormat,
                            onClick = { onOpen(photo) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DaySegmentHeader(
    group: DaySegmentGroup,
    timeFormat: DateTimeFormatter,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val thumbs = group.photos.take(2)
    val times = group.photos.mapNotNull { it.capturedAt }.sortedBy { it.toInstant() }
    val rangeLabel = when {
        times.isEmpty() -> ""
        times.size == 1 -> times.first().format(timeFormat)
        else -> "${times.first().format(timeFormat)} – ${times.last().format(timeFormat)}"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = DayFramesTheme.spacing.space4),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(if (thumbs.size > 1) 46.dp else 28.dp)
                .height(28.dp),
        ) {
            thumbs.forEachIndexed { idx, photo ->
                JournalImage(
                    photo = photo,
                    size = 120,
                    modifier = Modifier
                        .offset(x = (idx * 18).dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .border(2.dp, colors.bgRaised, CircleShape),
                    scale = ContentScale.Crop,
                    showVideoBadge = false,
                )
            }
        }
        Text(
            text = stringResource(group.bucket.labelRes),
            style = typography.headline,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (rangeLabel.isNotEmpty()) {
            Text(
                text = rangeLabel,
                style = typography.timestamp,
                color = colors.textTertiary,
            )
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
        ?: stringResource(R.string.dayline_untitled_moment)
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
            Text(
                text = caption,
                style = typography.calloutMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DaylinePrivacySheet(
    onDismiss: () -> Unit,
    onGallery: () -> Unit,
    onOpenProfile: () -> Unit,
    onReplayOnboarding: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.bgRaised,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = DayFramesTheme.radii.lg, topEnd = DayFramesTheme.radii.lg),
        scrimColor = colors.bgScrim,
        dragHandle = { HomeSheetHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DayFramesTheme.spacing.space20)
                .padding(bottom = DayFramesTheme.spacing.space24),
            verticalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space12),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_dl_lock),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.accentAmber,
                )
                Text(
                    text = stringResource(R.string.dayline_privacy_sheet_title),
                    style = typography.displayTitle2,
                    color = colors.textPrimary,
                )
            }
            Text(
                text = stringResource(R.string.dayline_privacy_sheet_body),
                style = typography.callout,
                color = colors.textSecondary,
            )
            HomeMenuRow(
                icon = R.drawable.ic_dl_photo,
                label = stringResource(R.string.gallery),
                onClick = {
                    onDismiss()
                    onGallery()
                },
            )
            HomeMenuRow(
                icon = R.drawable.ic_dl_person,
                label = stringResource(R.string.profile),
                onClick = {
                    onDismiss()
                    onOpenProfile()
                },
            )
            HomeMenuRow(
                icon = R.drawable.ic_dl_memories,
                label = stringResource(R.string.profile_replay_onboarding),
                onClick = {
                    onDismiss()
                    onReplayOnboarding()
                },
            )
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
