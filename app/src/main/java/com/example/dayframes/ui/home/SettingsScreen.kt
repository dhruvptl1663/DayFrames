package com.example.dayframes.ui.home

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dayframes.R
import com.example.dayframes.ui.components.DaylineIconCircleButton
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.components.topInnerHighlight
import com.example.dayframes.ui.onboarding.DaylineSettings
import com.example.dayframes.ui.onboarding.OnboardingRecord
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.ambientScreenBackground
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

// Figma "12 · Settings" metrics (402 pt frame, 1 pt = 1 dp).
private val SettingsGroupShape = RoundedCornerShape(20.dp)
private val SettingsRowHeight = 56.dp
private val SettingsSheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
private val WheelItemHeight = 28.dp
private const val WheelVisibleItems = 5
private const val WheelLoopRepeats = 400

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    photos: List<JournalPhoto>,
    prefs: OnboardingRecord,
    settings: DaylineSettings,
    onUpdateSettings: (DaylineSettings) -> Unit,
    onUpdateReminder: (enabled: Boolean, hour24: Int, minute: Int) -> Unit,
    onDeleteAllData: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val scope = rememberCoroutineScope()

    var overflowMenuOpen by remember { mutableStateOf(false) }
    var reminderSheetOpen by remember { mutableStateOf(false) }
    var exportSheetOpen by remember { mutableStateOf(false) }
    var deleteAllSheetOpen by remember { mutableStateOf(false) }

    val reminderValueText = if (prefs.reminderEnabled) {
        format12HourTime(prefs.reminderHour, prefs.reminderMinute)
    } else {
        stringResource(R.string.profile_reminder_off)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .ambientScreenBackground()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
    ) {
        // Top Bar: 52 tall, 20 side padding, 4 below the status bar.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp)
                .height(52.dp),
        ) {
            DaylineIconCircleButton(
                icon = R.drawable.ic_dl_chevron_left,
                contentDescription = stringResource(R.string.onboarding_back),
                onClick = onBack,
                size = 40.dp,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            Text(
                text = stringResource(R.string.dayline_settings),
                style = typography.headline,
                color = colors.textPrimary,
                modifier = Modifier.align(Alignment.Center),
            )
            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                DaylineIconCircleButton(
                    icon = R.drawable.ic_dl_ellipsis,
                    contentDescription = stringResource(R.string.home_actions),
                    onClick = { overflowMenuOpen = true },
                    size = 40.dp,
                )
                DropdownMenu(
                    expanded = overflowMenuOpen,
                    onDismissRequest = { overflowMenuOpen = false },
                    containerColor = colors.bgCard,
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 0.dp,
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.profile_replay_onboarding),
                                style = typography.body,
                                color = colors.textPrimary,
                            )
                        },
                        onClick = {
                            overflowMenuOpen = false
                            onReplayOnboarding()
                        },
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "settings-privacy") {
                SettingsGroup(title = stringResource(R.string.dayline_section_privacy)) {
                    SettingsToggleRow(
                        icon = R.drawable.ic_dl_faceid,
                        label = stringResource(R.string.dayline_face_id_lock),
                        checked = settings.appLockEnabled,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(appLockEnabled = it))
                        },
                    )
                }
            }

            item(key = "settings-reminder") {
                SettingsGroup(title = stringResource(R.string.dayline_section_reminder)) {
                    SettingsValueRow(
                        icon = R.drawable.ic_dl_bell,
                        label = stringResource(R.string.dayline_daily_reminder),
                        value = reminderValueText,
                        onClick = { reminderSheetOpen = true },
                    )
                }
            }

            item(key = "settings-camera") {
                SettingsGroup(title = stringResource(R.string.dayline_section_camera)) {
                    SettingsValueRow(
                        icon = R.drawable.ic_dl_camera,
                        label = stringResource(R.string.dayline_camera_default),
                        value = stringResource(
                            if (settings.cameraDefaultVideo) R.string.settings_camera_video else R.string.settings_camera_photo,
                        ),
                        onClick = {
                            onUpdateSettings(settings.copy(cameraDefaultVideo = !settings.cameraDefaultVideo))
                        },
                    )
                    SettingsRowDivider()
                    SettingsValueRow(
                        icon = R.drawable.ic_dl_video,
                        label = stringResource(R.string.dayline_video_length),
                        value = stringResource(R.string.settings_video_length_value, settings.videoLengthSeconds),
                        onClick = {
                            val nextLength = when (settings.videoLengthSeconds) {
                                10 -> 15
                                15 -> 30
                                else -> 10
                            }
                            onUpdateSettings(settings.copy(videoLengthSeconds = nextLength))
                        },
                    )
                    SettingsRowDivider()
                    SettingsToggleRow(
                        icon = R.drawable.ic_dl_photo,
                        label = stringResource(R.string.dayline_save_copy_photos),
                        checked = settings.saveCopyToPhotos,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(saveCopyToPhotos = it))
                        },
                    )
                }
            }

            item(key = "settings-data") {
                SettingsGroup(title = stringResource(R.string.dayline_section_your_data)) {
                    SettingsValueRow(
                        icon = R.drawable.ic_dl_export,
                        label = stringResource(R.string.dayline_export_a_day),
                        value = stringResource(R.string.dayline_choose),
                        onClick = { exportSheetOpen = true },
                    )
                    SettingsRowDivider()
                    // Backup note: pad 16, cloud 18, gap 12, Footnote / Text Secondary.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_dl_cloud),
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.dayline_backup_note),
                            style = typography.footnote,
                            color = colors.textSecondary,
                        )
                    }
                    SettingsRowDivider()
                    SettingsRowBase(onClick = { deleteAllSheetOpen = true }) {
                        SettingsIconTile(
                            icon = R.drawable.ic_dl_trash,
                            background = colors.statusDanger,
                            tint = colors.textPrimary,
                        )
                        Text(
                            text = stringResource(R.string.dayline_delete_all_data),
                            style = typography.body,
                            color = colors.statusDanger,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item(key = "settings-bottom-inset") {
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }

    if (reminderSheetOpen) {
        DailyReminderSheet(
            initialHour24 = prefs.reminderHour,
            initialMinute = prefs.reminderMinute,
            onDismiss = { reminderSheetOpen = false },
            onSave = { hour24, minute ->
                onUpdateReminder(true, hour24, minute)
                reminderSheetOpen = false
            },
            onTurnOff = {
                onUpdateReminder(false, prefs.reminderHour, prefs.reminderMinute)
                reminderSheetOpen = false
            },
        )
    }

    if (exportSheetOpen) {
        val byDate = remember(photos) {
            photos.groupBy { it.date }.entries.sortedByDescending { it.key }
        }
        SettingsSheet(onDismiss = { exportSheetOpen = false }) {
            Text(
                text = stringResource(R.string.dayline_export_a_day),
                style = typography.displayTitle2,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(16.dp))
            if (byDate.isEmpty()) {
                Text(
                    text = stringResource(R.string.dayline_no_moments_day),
                    style = typography.footnote,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                val fmt = remember { DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.getDefault()) }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                        .clip(SettingsGroupShape)
                        .background(colors.bgRaised)
                        .border(1.dp, colors.strokeHairline, SettingsGroupShape),
                ) {
                    itemsIndexed(byDate, key = { _, entry -> entry.key.toEpochDay() }) { index, (date, dayPhotos) ->
                        if (index > 0) SettingsRowDivider()
                        SettingsRowBase(
                            onClick = {
                                exportSheetOpen = false
                                scope.launch {
                                    val ok = runCatching {
                                        dayPhotos.forEach { saveMemoryToGallery(context, it) }
                                    }.isSuccess
                                    Toast.makeText(
                                        context,
                                        if (ok) R.string.saved_to_gallery else R.string.memory_action_failed,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                        ) {
                            SettingsIconTile(icon = R.drawable.ic_dl_calendar)
                            Text(
                                text = date.format(fmt),
                                style = typography.body,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            SettingsValueTrailing(
                                value = pluralStringResource(
                                    R.plurals.dayline_moments_count,
                                    dayPhotos.size,
                                    dayPhotos.size,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    if (deleteAllSheetOpen) {
        DeleteAllDataSheet(
            momentCount = photos.size,
            onDismiss = { deleteAllSheetOpen = false },
            onConfirm = {
                deleteAllSheetOpen = false
                onDeleteAllData()
            },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Grouped list (Settings Row component)
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DayFramesTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = DayFramesTheme.typography.caps,
            color = colors.textTertiary,
        )
        // Solid grouped card: #141416 rows, radius 20, hairline. Not glass, no elevation.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SettingsGroupShape)
                .background(colors.bgRaised)
                .border(1.dp, colors.strokeHairline, SettingsGroupShape),
            content = content,
        )
    }
}

@Composable
private fun SettingsRowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(DayFramesTheme.colors.strokeHairline),
    )
}

@Composable
private fun SettingsRowBase(
    onClick: (() -> Unit)?,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(SettingsRowHeight)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun SettingsIconTile(
    @DrawableRes icon: Int,
    background: Color = DayFramesTheme.colors.bgGlassStrong,
    tint: Color = DayFramesTheme.colors.textPrimary,
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun SettingsValueTrailing(value: String) {
    val colors = DayFramesTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = value,
            style = DayFramesTheme.typography.callout,
            color = colors.textSecondary,
            maxLines = 1,
        )
        Icon(
            painter = painterResource(R.drawable.ic_dl_chevron_right),
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun SettingsToggleRow(
    @DrawableRes icon: Int,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SettingsRowBase(onClick = { onCheckedChange(!checked) }) {
        SettingsIconTile(icon)
        Text(
            text = label,
            style = DayFramesTheme.typography.body,
            color = DayFramesTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        DaylineToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsValueRow(
    @DrawableRes icon: Int,
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    SettingsRowBase(onClick = onClick) {
        SettingsIconTile(icon)
        Text(
            text = label,
            style = DayFramesTheme.typography.body,
            color = DayFramesTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        SettingsValueTrailing(value)
    }
}

/** Figma Toggle: 51 x 31 pill, 2 pt padding, 27 pt white knob; on = amber, off = #2C2C30. */
@Composable
private fun DaylineToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = DayFramesTheme.colors
    val animate = motionEnabled()
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = if (animate) spring(dampingRatio = 0.8f, stiffness = 700f) else snap(),
        label = "toggleKnob",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accentAmber else colors.bgControl,
        animationSpec = if (animate) MotionSpecs.ColorTween else snap(),
        label = "toggleTrack",
    )
    Box(
        modifier = Modifier
            .width(51.dp)
            .height(31.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable { onCheckedChange(!checked) }
            .padding(2.dp),
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobOffset)
                .size(27.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Sheets
// ---------------------------------------------------------------------------------------------

/** Figma Bottom Sheet: #141416, top radius 32, hairline, 1 pt top highlight, grabber, pad 8/20/40/20. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSheet(
    onDismiss: () -> Unit,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DayFramesTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SettingsSheetShape,
        containerColor = colors.bgRaised,
        contentColor = colors.textPrimary,
        tonalElevation = 0.dp,
        scrimColor = colors.bgScrim,
        dragHandle = { SettingsSheetGrabber() },
        modifier = Modifier
            .border(1.dp, colors.strokeHairline, SettingsSheetShape)
            .topInnerHighlight(colors.glassInnerHighlight, SettingsSheetShape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }
}

@Composable
private fun SettingsSheetGrabber() {
    Box(
        modifier = Modifier
            .padding(top = 9.dp)
            .size(width = 36.dp, height = 5.dp)
            .clip(CircleShape)
            .background(Color.White),
    )
}

@Composable
private fun DailyReminderSheet(
    initialHour24: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onSave: (hour24: Int, minute: Int) -> Unit,
    onTurnOff: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography

    var isPm by remember { mutableStateOf(initialHour24 >= 12) }
    var hour12 by remember {
        val h = initialHour24 % 12
        mutableIntStateOf(if (h == 0) 12 else h)
    }
    var minuteStep by remember { mutableIntStateOf(((initialMinute / 5) * 5).coerceIn(0, 55)) }

    SettingsSheet(onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.dayline_daily_reminder),
            style = typography.displayTitle2,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.dayline_reminder_subtitle),
            style = typography.footnote,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(16.dp))

        // Time Wheel: 190 tall, selection band 40 tall (white 12%, r12), three 80 pt columns.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.bgGlassStrong),
            )
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TimeWheel(
                    count = 12,
                    looping = true,
                    initialIndex = hour12 - 1,
                    label = { (it + 1).toString() },
                    accessibilityLabel = stringResource(R.string.settings_wheel_hour),
                    onSelected = { hour12 = it + 1 },
                )
                TimeWheel(
                    count = 12,
                    looping = true,
                    initialIndex = minuteStep / 5,
                    label = { String.format(Locale.US, "%02d", it * 5) },
                    accessibilityLabel = stringResource(R.string.settings_wheel_minute),
                    onSelected = { minuteStep = it * 5 },
                )
                TimeWheel(
                    count = 2,
                    looping = false,
                    initialIndex = if (isPm) 1 else 0,
                    label = { if (it == 0) "AM" else "PM" },
                    accessibilityLabel = stringResource(R.string.settings_wheel_period),
                    onSelected = { isPm = it == 1 },
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        DaylinePillButton(
            label = stringResource(R.string.dayline_set_reminder),
            onClick = {
                val h24 = when {
                    !isPm && hour12 == 12 -> 0
                    !isPm -> hour12
                    hour12 == 12 -> 12
                    else -> hour12 + 12
                }
                onSave(h24, minuteStep)
            },
            style = DaylinePillStyle.Amber,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        DaylinePillButton(
            label = stringResource(R.string.dayline_turn_off_reminder),
            onClick = onTurnOff,
            style = DaylinePillStyle.Text,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * One column of the reminder wheel. Five 28 pt slots; the centred slot is Title 2 white, its
 * neighbours Body / Text Tertiary, the outer slots the same at 40%. Snaps to a slot on fling;
 * tapping a slot scrolls it into the selection band.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimeWheel(
    count: Int,
    looping: Boolean,
    initialIndex: Int,
    label: (Int) -> String,
    accessibilityLabel: String,
    onSelected: (Int) -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val animate = motionEnabled()
    val scope = rememberCoroutineScope()
    val latestOnSelected by rememberUpdatedState(onSelected)
    val sidePadding = WheelVisibleItems / 2 // empty slots before/after a non-looping list

    // List index of the slot shown in the selection band = firstVisibleItemIndex + sidePadding.
    val itemCount = if (looping) count * WheelLoopRepeats else count + sidePadding * 2
    val initialCenter = if (looping) count * (WheelLoopRepeats / 2) + initialIndex else initialIndex + sidePadding
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialCenter - sidePadding)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val itemHeightPx = with(LocalDensity.current) { WheelItemHeight.toPx() }

    val centerIndex by remember {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            val rounded = if (listState.firstVisibleItemScrollOffset > itemHeightPx / 2f) first + 1 else first
            rounded + sidePadding
        }
    }
    val selectedValue = if (looping) {
        centerIndex.mod(count)
    } else {
        (centerIndex - sidePadding).coerceIn(0, count - 1)
    }
    LaunchedEffect(selectedValue) { latestOnSelected(selectedValue) }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(80.dp)
            .height(WheelItemHeight * WheelVisibleItems)
            .semantics { contentDescription = "$accessibilityLabel, ${label(selectedValue)}" },
    ) {
        items(itemCount) { index ->
            val value = if (looping) index.mod(count) else index - sidePadding
            val isReal = looping || value in 0 until count
            val distance = abs(index - centerIndex)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WheelItemHeight)
                    .then(
                        if (isReal && distance != 0) {
                            Modifier.clickable {
                                scope.launch {
                                    val target = (index - sidePadding).coerceAtLeast(0)
                                    if (animate) listState.animateScrollToItem(target) else listState.scrollToItem(target)
                                }
                            }
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isReal) {
                    Text(
                        text = label(value),
                        style = if (distance == 0) typography.displayTitle2 else typography.body,
                        color = if (distance == 0) colors.textPrimary else colors.textTertiary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.alpha(if (distance >= 2) 0.4f else 1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DeleteAllDataSheet(
    momentCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val focusManager = LocalFocusManager.current
    val confirmWord = stringResource(R.string.settings_delete_confirm_hint)
    var confirmInput by remember { mutableStateOf("") }
    val confirmed = confirmInput.trim().equals(confirmWord, ignoreCase = true) ||
        confirmInput.trim().equals("delete", ignoreCase = true)

    SettingsSheet(onDismiss = onDismiss, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(colors.statusDanger),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_dl_trash),
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.dayline_delete_all_title),
            style = typography.displayTitle2,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.dayline_delete_all_body, momentCount),
            style = typography.callout,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(16.dp))

        // Text Field: 52 tall, #1C1C1F, radius 16, pad 16; focused = amber hairline + amber caret.
        val interaction = remember { MutableInteractionSource() }
        val focused by interaction.collectIsFocusedAsState()
        val fieldShape = RoundedCornerShape(16.dp)
        BasicTextField(
            value = confirmInput,
            onValueChange = { confirmInput = it },
            singleLine = true,
            textStyle = typography.body.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accentAmber),
            interactionSource = interaction,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(fieldShape)
                        .background(colors.bgCard)
                        .border(1.dp, if (focused) colors.accentAmber else colors.strokeHairline, fieldShape)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (confirmInput.isEmpty()) {
                        Text(
                            text = confirmWord,
                            style = typography.body,
                            color = colors.textTertiary,
                        )
                    }
                    innerTextField()
                }
            },
        )
        Spacer(Modifier.height(16.dp))
        DaylinePillButton(
            label = stringResource(R.string.dayline_delete_everything),
            onClick = onConfirm,
            style = DaylinePillStyle.Danger,
            enabled = confirmed,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        DaylinePillButton(
            label = stringResource(R.string.cancel),
            onClick = onDismiss,
            style = DaylinePillStyle.Text,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun format12HourTime(hour24: Int, minute: Int): String {
    val suffix = if (hour24 >= 12) "PM" else "AM"
    val h = (hour24 % 12).let { if (it == 0) 12 else it }
    return String.format(Locale.US, "%d:%02d %s", h, minute, suffix)
}
