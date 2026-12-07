package com.example.dayframes.ui.home

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dayframes.R
import com.example.dayframes.ui.components.DaylineIconCircleButton
import com.example.dayframes.ui.theme.DayFramesTheme
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

// Figma "9 · Calendar" (frames 4:4295 / 4:4297) + "Calendar Day" component (4:1702).
private val CalendarCellWidth = 48.dp
private val CalendarCellHeight = 56.dp
private val CalendarCellShape = RoundedCornerShape(16.dp)
private val CalendarPipShape = RoundedCornerShape(4.dp)
private val DayListShape = RoundedCornerShape(28.dp)

@Composable
internal fun JournalCalendar(
    today: LocalDate,
    selected: LocalDate,
    photos: List<JournalPhoto>,
    modifier: Modifier,
    list: LazyListState,
    loading: Boolean,
    canAdd: Boolean,
    onSelect: (LocalDate) -> Unit,
    onOpen: (JournalPhoto) -> Unit,
    onAdd: () -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val month = YearMonth.from(selected)
    val firstWeekday = DayOfWeek.MONDAY
    val byDate = remember(photos) { photos.groupBy { it.date } }
    val activeMemories = byDate[selected].orEmpty()

    val fullDate = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    val monthOnlyFormat = remember(locale) { DateTimeFormatter.ofPattern("LLLL", locale) }
    val yearOnlyFormat = remember(locale) { DateTimeFormatter.ofPattern("yyyy", locale) }
    val daySheetDateFormat = remember(locale) { DateTimeFormatter.ofPattern("EEEE, d MMM", locale) }
    val is24Hour = DateFormat.is24HourFormat(context)
    val timeFormat = remember(locale, is24Hour) {
        DateTimeFormatter.ofPattern(if (is24Hour) "H:mm" else "h:mm a", locale)
    }

    var choosingMonth by rememberSaveable { mutableStateOf(false) }
    val animated = motionEnabled()
    val scope = rememberCoroutineScope()
    val navigate = { date: LocalDate ->
        onSelect(date)
        scope.launch { list.scrollToItem(0) }
        Unit
    }

    Column(
        modifier = modifier,
    ) {
        // Month Header — 362 x 36, body pad top 4 / sides 20.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp)
                .height(36.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.calendar_jump),
                    ) { choosingMonth = true },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = month.format(monthOnlyFormat).replaceFirstChar { it.titlecase(locale) },
                    style = typography.displayTitle1,
                    color = colors.textPrimary,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    text = month.format(yearOnlyFormat),
                    style = typography.displayTitle2,
                    color = colors.textTertiary,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DaylineIconCircleButton(
                    icon = R.drawable.ic_dl_chevron_left,
                    contentDescription = stringResource(R.string.previous_month),
                    onClick = { navigate(selected.minusMonths(1)) },
                    enabled = month > YearMonth.of(1, 1),
                    size = 36.dp,
                    iconSize = 18.dp,
                )
                DaylineIconCircleButton(
                    icon = R.drawable.ic_dl_chevron_right,
                    contentDescription = stringResource(R.string.next_month),
                    onClick = { navigate(selected.plusMonths(1)) },
                    enabled = month < YearMonth.of(9999, 12),
                    size = 36.dp,
                    iconSize = 18.dp,
                )
            }
        }

        // Body: grid + day list scroll together above the floating tab bar
        // (HomeScreen already reserves the tab bar height via the modifier's bottom padding).
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            state = list,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "calendar-grid") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    // Weekdays — 16 pt row, SemiBold 12 / +8% tracking, tertiary.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        repeat(7) { offset ->
                            val weekday = firstWeekday.plus(offset.toLong())
                            Box(
                                modifier = calendarColumn(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = weekday.getDisplayName(TextStyle.NARROW, locale),
                                    style = typography.caps,
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = month,
                        transitionSpec = {
                            if (!animated) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                val forward = targetState > initialState
                                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) {
                                    if (forward) it / 8 else -it / 8
                                } + fadeIn(tween(200))) togetherWith
                                    (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) {
                                        if (forward) -it / 10 else it / 10
                                    } + fadeOut(tween(150))) using SizeTransform(clip = false)
                            }
                        },
                        label = "CalendarMonthGrid",
                    ) { targetMonth ->
                        val targetStart = targetMonth.atDay(1)
                        val targetLeading = Math.floorMod(targetStart.dayOfWeek.value - firstWeekday.value, 7)
                        val targetGridStart = targetStart.minusDays(targetLeading.toLong())
                        val weeks = (targetLeading + targetMonth.lengthOfMonth() + 6) / 7

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(weeks) { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    repeat(7) { col ->
                                        val date = targetGridStart.plusDays((week * 7 + col).toLong())
                                        val inMonth = date.month == targetMonth.month
                                        val dayPhotos = byDate[date].orEmpty()
                                        val summary = pluralStringResource(
                                            R.plurals.dayline_moments_count,
                                            dayPhotos.size,
                                            dayPhotos.size,
                                        )
                                        val description = listOfNotNull(
                                            date.format(fullDate),
                                            stringResource(R.string.today).takeIf { date == today },
                                            summary,
                                        ).joinToString(", ")

                                        DaylineCalendarCell(
                                            date = date,
                                            inMonth = inMonth,
                                            isSelected = date == selected,
                                            isToday = date == today,
                                            preview = dayPhotos.firstOrNull(),
                                            description = description,
                                            modifier = calendarColumn(),
                                            onSelect = { navigate(date) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "day-list-card") {
                val empty = !loading && activeMemories.isEmpty()
                // Day List — #141416, hairline, r28. Moments: pad 16 / gap 8. Empty: pad 24 / gap 12.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DayListShape)
                        .background(colors.bgRaised)
                        .border(1.dp, colors.strokeHairline, DayListShape)
                        .then(
                            if (empty) {
                                Modifier
                                    .clickable(
                                        enabled = canAdd && selected == today,
                                        role = Role.Button,
                                        onClick = onAdd,
                                    )
                                    .padding(24.dp)
                            } else {
                                Modifier.padding(16.dp)
                            },
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (empty) 12.dp else 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = selected.format(daySheetDateFormat),
                            style = typography.headline,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = pluralStringResource(
                                R.plurals.dayline_moments_count,
                                activeMemories.size,
                                activeMemories.size,
                            ),
                            style = typography.timestamp,
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }

                    when {
                        loading && activeMemories.isEmpty() -> {
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.accentAmber,
                                trackColor = colors.strokeHairline,
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        empty -> DayListEmpty()
                        else -> {
                            activeMemories.forEach { photo ->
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
    }

    if (choosingMonth) {
        CalendarMonthPicker(month, onDismiss = { choosingMonth = false }) { target ->
            choosingMonth = false
            navigate(target.atDay(minOf(selected.dayOfMonth, target.lengthOfMonth())))
        }
    }
}

/** A 48 pt column that shrinks on narrow screens; leftover row width is spread by SpaceBetween. */
private fun RowScope.calendarColumn(): Modifier = Modifier
    .weight(1f, fill = false)
    .widthIn(max = CalendarCellWidth)
    .fillMaxWidth()

@Composable
private fun ColumnScope.DayListEmpty() {
    val colors = DayFramesTheme.colors
    Icon(
        painter = painterResource(R.drawable.ic_dl_calendar),
        contentDescription = null,
        tint = colors.textIdle,
        modifier = Modifier.size(28.dp),
    )
    Text(
        text = stringResource(R.string.dayline_no_moments_day),
        style = DayFramesTheme.typography.callout,
        color = colors.textSecondary,
    )
}

@Composable
private fun DaylineCalendarCell(
    date: LocalDate,
    inMonth: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    preview: JournalPhoto?,
    description: String,
    modifier: Modifier,
    onSelect: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val textColor = when {
        isSelected -> colors.textOnLight
        !inMonth -> colors.textIdle
        else -> colors.textPrimary
    }

    // Calendar Day: 48 x 56, r16, vertical stack (day 20 pt · gap 4 · pip 14 / dot 6) centred.
    Column(
        modifier = modifier
            .height(CalendarCellHeight)
            .clip(CalendarCellShape)
            .background(if (isSelected) colors.bgInverse else Color.Transparent)
            .selectable(
                selected = isSelected,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onSelect,
            )
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = DayFramesTheme.typography.calloutMedium,
            color = textColor,
            maxLines = 1,
        )
        when {
            !inMonth -> Spacer(Modifier.size(6.dp))
            preview != null -> {
                JournalImage(
                    photo = preview,
                    size = 64,
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CalendarPipShape)
                        .border(1.dp, colors.strokeStrong, CalendarPipShape),
                    scale = ContentScale.Crop,
                    showVideoBadge = false,
                )
            }
            isToday -> {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.accentAmber),
                )
            }
            else -> Spacer(Modifier.size(6.dp))
        }
    }
}
