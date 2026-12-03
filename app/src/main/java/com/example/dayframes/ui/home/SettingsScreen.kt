package com.example.dayframes.ui.home

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dayframes.R
import com.example.dayframes.ui.components.DaylineIconCircleButton
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.onboarding.DaylineSettings
import com.example.dayframes.ui.onboarding.OnboardingRecord
import com.example.dayframes.ui.theme.DayFramesTheme
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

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
            .background(colors.bgBase)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            DaylineIconCircleButton(
                icon = R.drawable.ic_dl_chevron_left,
                contentDescription = stringResource(R.string.onboarding_back),
                onClick = onBack,
                size = 40.dp,
            )
            Text(
                text = stringResource(R.string.dayline_settings),
                style = typography.headline,
                color = colors.textPrimary,
            )
            Box {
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
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.profile_replay_onboarding),
                                style = typography.calloutMedium,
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "settings-privacy") {
                SettingsSection(title = stringResource(R.string.dayline_section_privacy)) {
                    SettingsSwitchRow(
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
                SettingsSection(title = stringResource(R.string.dayline_section_reminder)) {
                    SettingsChevronRow(
                        icon = R.drawable.ic_dl_bell,
                        label = stringResource(R.string.dayline_daily_reminder),
                        value = reminderValueText,
                        onClick = { reminderSheetOpen = true },
                    )
                }
            }

            item(key = "settings-camera") {
                SettingsSection(title = stringResource(R.string.dayline_section_camera)) {
                    SettingsChevronRow(
                        icon = R.drawable.ic_dl_camera,
                        label = stringResource(R.string.dayline_camera_default),
                        value = if (settings.cameraDefaultVideo) "Video" else "Photo",
                        onClick = {
                            onUpdateSettings(settings.copy(cameraDefaultVideo = !settings.cameraDefaultVideo))
                        },
                    )
                    SettingsRowDivider()
                    SettingsChevronRow(
                        icon = R.drawable.ic_dl_video,
                        label = stringResource(R.string.dayline_video_length),
                        value = "${settings.videoLengthSeconds}s",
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
                    SettingsSwitchRow(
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
                SettingsSection(title = stringResource(R.string.dayline_section_your_data)) {
                    SettingsChevronRow(
                        icon = R.drawable.ic_dl_export,
                        label = stringResource(R.string.dayline_export_a_day),
                        value = stringResource(R.string.dayline_choose),
                        onClick = { exportSheetOpen = true },
                    )
                    SettingsRowDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_dl_cloud),
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.dayline_backup_note),
                            style = typography.timestamp,
                            color = colors.textTertiary,
                        )
                    }
                    SettingsRowDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { deleteAllSheetOpen = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.statusDanger),
                        )
                        Text(
                            text = stringResource(R.string.dayline_delete_all_data),
                            style = typography.calloutMedium,
                            color = colors.statusDanger,
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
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
        ModalBottomSheet(
            onDismissRequest = { exportSheetOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = colors.bgCard,
            contentColor = colors.textPrimary,
            dragHandle = { HomeSheetHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.dayline_export_a_day),
                    style = typography.displayTitle2,
                    color = colors.textPrimary,
                )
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
                        modifier = Modifier.height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(byDate, key = { it.key.toEpochDay() }) { (date, dayPhotos) ->
                            Surface(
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
                                shape = RoundedCornerShape(16.dp),
                                color = colors.bgRaised,
                                border = BorderStroke(1.dp, colors.strokeHairline),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = date.format(fmt),
                                        style = typography.calloutMedium,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.dayline_moments_count,
                                            dayPhotos.size,
                                            dayPhotos.size,
                                        ),
                                        style = typography.timestamp,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (deleteAllSheetOpen) {
        var confirmInput by remember { mutableStateOf("") }
        val confirmed = confirmInput.trim().equals("delete", ignoreCase = true)
        ModalBottomSheet(
            onDismissRequest = { deleteAllSheetOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = colors.bgCard,
            contentColor = colors.textPrimary,
            dragHandle = { HomeSheetHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(colors.statusDanger),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.dayline_delete_all_title),
                    style = typography.displayTitle2,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.dayline_delete_all_body, photos.size),
                    style = typography.footnote,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    value = confirmInput,
                    onValueChange = { confirmInput = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "delete",
                            color = colors.textTertiary,
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentAmber,
                        unfocusedBorderColor = colors.strokeStrong,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.accentAmber,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(18.dp))
                DaylinePillButton(
                    label = stringResource(R.string.dayline_delete_everything),
                    onClick = {
                        deleteAllSheetOpen = false
                        onDeleteAllData()
                    },
                    style = DaylinePillStyle.Danger,
                    enabled = confirmed,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                DaylinePillButton(
                    label = stringResource(R.string.cancel),
                    onClick = { deleteAllSheetOpen = false },
                    style = DaylinePillStyle.Text,
                )
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = typography.caps,
            color = colors.textTertiary,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.bgRaised,
            border = BorderStroke(1.dp, colors.strokeHairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 58.dp),
        color = DayFramesTheme.colors.strokeHairline,
    )
}

@Composable
private fun SettingsIconBox(icon: Int) {
    val colors = DayFramesTheme.colors
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.bgCard),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: Int,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconBox(icon)
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = typography.calloutMedium,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        DaylineToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsChevronRow(
    icon: Int,
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconBox(icon)
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = typography.calloutMedium,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = typography.footnote,
            color = colors.textTertiary,
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            painter = painterResource(R.drawable.ic_dl_chevron_right),
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun DaylineToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = DayFramesTheme.colors
    Box(
        modifier = Modifier
            .width(48.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(if (checked) colors.accentAmber else Color(0xFF34343A))
            .clickable { onCheckedChange(!checked) }
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .offset(x = if (checked) 20.dp else 0.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    var minuteStep by remember { mutableIntStateOf((initialMinute / 5) * 5) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.bgCard,
        contentColor = colors.textPrimary,
        dragHandle = { HomeSheetHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.dayline_daily_reminder),
                style = typography.displayTitle2,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.dayline_reminder_subtitle),
                style = typography.footnote,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(22.dp))

            val prevHour = if (hour12 == 1) 12 else hour12 - 1
            val nextHour = if (hour12 == 12) 1 else hour12 + 1
            val prevMin = (minuteStep - 5 + 60) % 60
            val nextMin = (minuteStep + 5) % 60

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.bgControl),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WheelColumn(
                        above = prevHour.toString(),
                        current = hour12.toString(),
                        below = nextHour.toString(),
                        onStepUp = { hour12 = prevHour },
                        onStepDown = { hour12 = nextHour },
                    )
                    WheelColumn(
                        above = String.format(Locale.US, "%02d", prevMin),
                        current = String.format(Locale.US, "%02d", minuteStep),
                        below = String.format(Locale.US, "%02d", nextMin),
                        onStepUp = { minuteStep = prevMin },
                        onStepDown = { minuteStep = nextMin },
                    )
                    WheelColumn(
                        above = if (isPm) "AM" else "",
                        current = if (isPm) "PM" else "AM",
                        below = if (!isPm) "PM" else "",
                        onStepUp = { isPm = !isPm },
                        onStepDown = { isPm = !isPm },
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            DaylinePillButton(
                label = stringResource(R.string.dayline_set_reminder),
                onClick = {
                    val h24 = when {
                        !isPm && hour12 == 12 -> 0
                        !isPm -> hour12
                        isPm && hour12 == 12 -> 12
                        else -> hour12 + 12
                    }
                    onSave(h24, minuteStep)
                },
                style = DaylinePillStyle.Amber,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                DaylinePillButton(
                    label = stringResource(R.string.dayline_turn_off_reminder),
                    onClick = onTurnOff,
                    style = DaylinePillStyle.Text,
                )
            }
        }
    }
}

@Composable
private fun WheelColumn(
    above: String,
    current: String,
    below: String,
    onStepUp: () -> Unit,
    onStepDown: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    Column(
        modifier = Modifier.width(64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = above,
            style = typography.footnote,
            color = colors.textIdle,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = above.isNotEmpty(), onClick = onStepUp)
                .padding(horizontal = 10.dp, vertical = 2.dp),
        )
        Text(
            text = current,
            style = typography.displayTitle2.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
        )
        Text(
            text = below,
            style = typography.footnote,
            color = colors.textIdle,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = below.isNotEmpty(), onClick = onStepDown)
                .padding(horizontal = 10.dp, vertical = 2.dp),
        )
    }
}

private fun format12HourTime(hour24: Int, minute: Int): String {
    val suffix = if (hour24 >= 12) "PM" else "AM"
    val h = (hour24 % 12).let { if (it == 0) 12 else it }
    return String.format(Locale.US, "%d:%02d %s", h, minute, suffix)
}
